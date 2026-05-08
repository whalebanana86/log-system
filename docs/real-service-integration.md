# 실제 서비스 연동 가이드

이 문서는 현재 만든 로그 분석 시스템을 실제 서비스에 어떻게 붙이는지 설명합니다.

핵심은 어렵지 않습니다.

실제 서비스가 로그를 파일로만 남기지 말고, 구조화된 JSON 형태로 Collector API로 보내면 됩니다.

## 1. 연동 방식 개요

현재 시스템은 아래 방식으로 붙습니다.

1. 실제 서비스에서 로그 이벤트 생성
2. 로그 이벤트를 JSON으로 변환
3. Collector API `POST /api/v1/logs` 호출
4. Portfolio Log가 Kafka, Elasticsearch, Kibana로 처리

즉, 각 서비스는 이 시스템에 대해 "로그 생산자" 역할만 하면 됩니다.

## 2. 어떤 서비스에 붙일 수 있나

대표적으로 아래에 붙일 수 있습니다.

- Spring Boot 백엔드
- Node.js API 서버
- Python FastAPI 서버
- 배치 애플리케이션
- 게이트웨이 서버

공통 요구사항은 하나입니다.

- HTTP로 JSON POST를 보낼 수 있어야 한다

## 3. 최소 연동 데이터

실제 서비스가 최소한 보내야 하는 필드는 아래입니다.

- `timestamp`
- `service`
- `level`
- `message`
- `host`
- `environment`

가능하면 같이 보내는 게 좋은 필드:

- `method`
- `version`
- `traceId`
- `spanId`
- `statusCode`
- `durationMs`
- `path`
- `metadata`

## 4. 추천 로그 스키마

```json
{
  "timestamp": "2026-04-17T10:15:30Z",
  "service": "payment-api",
  "method": "POST",
  "version": "1.0.3",
  "level": "ERROR",
  "message": "Payment timeout",
  "traceId": "trace-123",
  "spanId": "span-456",
  "host": "payment-api-1",
  "environment": "prod",
  "statusCode": 500,
  "durationMs": 2450,
  "path": "/payments/approve",
  "metadata": {
    "region": "ap-northeast-2"
  }
}
```

## 5. Spring Boot 서비스에 붙이는 방법

가장 현실적인 방식은 애플리케이션 내부에서 에러 이벤트나 주요 운영 이벤트를 Collector API로 보내는 것입니다.

### 방법 A: 별도 LogClient 컴포넌트 사용

예시 흐름:

1. 서비스 내부에서 예외 발생
2. `LogCollectorClient`가 Portfolio Log로 JSON 전송

예시 코드:

```java
public record LogPayload(
    Instant timestamp,
    String service,
    String method,
    String version,
    String level,
    String message,
    String traceId,
    String spanId,
    String host,
    String environment,
    Integer statusCode,
    Long durationMs,
    String path,
    Map<String, String> metadata
) {
}
```

```java
@Component
public class LogCollectorClient {

  private final RestClient restClient;

  public LogCollectorClient() {
    this.restClient = RestClient.builder()
        .baseUrl("http://portfolio-log-host:8082")
        .build();
  }

  public void send(LogPayload payload) {
    restClient.post()
        .uri("/api/v1/logs")
        .body(payload)
        .retrieve()
        .toBodilessEntity();
  }
}
```

### 어디서 호출하면 되나

- 공통 예외 처리기
- 외부 API 호출 실패 지점
- 배치 실패 지점
- 주요 비즈니스 이벤트 발생 지점

예:

- 결제 실패
- 주문 생성 실패
- 인증 실패 급증
- 특정 외부 연동 타임아웃

## 6. Spring Boot에서 더 좋은 방식

실서비스에서는 컨트롤러나 서비스 코드마다 직접 호출하는 것보다 공통 레이어에서 묶는 게 좋습니다.

추천 위치:

1. `@RestControllerAdvice`
2. `Filter` 또는 `Interceptor`
3. AOP
4. 로깅 Appender 확장

### 추천 구조

- 요청 성공/실패 로그는 `Filter` 또는 `Interceptor`
- 예외 로그는 `@RestControllerAdvice`
- 특정 도메인 이벤트는 서비스 계층에서 명시적으로 호출

## 7. Node.js 서비스에 붙이는 방법

예시:

```js
await fetch("http://portfolio-log-host:8082/api/v1/logs", {
  method: "POST",
  headers: { "Content-Type": "application/json" },
  body: JSON.stringify({
    timestamp: new Date().toISOString(),
    service: "node-api",
    method: "POST",
    version: "1.0.3",
    level: "ERROR",
    message: "Payment timeout",
    traceId: "trace-123",
    spanId: "span-456",
    host: "node-api-1",
    environment: "prod",
    statusCode: 500,
    durationMs: 2450,
    path: "/payments/approve",
    metadata: {
      region: "ap-northeast-2"
    }
  })
});
```

## 8. 운영 환경에서 실제로 붙일 때 주의할 점

### 1. 동기 호출 남발 금지

로그 전송 때문에 본 서비스 응답이 느려지면 안 됩니다.

추천:

- 비동기 전송
- 실패 시 본 요청 흐름은 최대한 막지 않기
- 큐 또는 버퍼 사용 고려

### 2. 모든 로그를 다 보내지 말 것

운영에서는 INFO 로그를 무한정 다 보내면 금방 폭증합니다.

추천:

- ERROR는 우선 전송
- WARN는 중요한 것만 전송
- INFO는 핵심 운영 이벤트만 전송

### 3. 서비스 이름 규칙 고정

예:

- `order-api`
- `payment-api`
- `user-api`

서비스 이름이 흔들리면 Kibana 집계가 쓸모없어집니다.

### 4. traceId를 가능하면 꼭 넣기

장애 분석은 결국 개별 요청을 다시 보는 작업입니다.

`traceId`가 있으면:

- 특정 장애 요청 추적
- 여러 서비스 간 연관성 추적

이게 훨씬 쉬워집니다.

### 5. host와 environment를 꼭 넣기

이유:

- 특정 인스턴스만 문제인지
- dev 문제인지 prod 문제인지

바로 분리할 수 있습니다.

### 6. durationMs, method, path를 같이 넣기

운영에서는 에러만 보는 것이 아닙니다.

이 필드가 있으면:

- 성공했지만 느린 API 찾기
- 특정 HTTP method별 지연 구분
- 특정 경로의 평균 응답시간 추적

즉, "깨진 것"뿐 아니라 "느려진 것"도 볼 수 있습니다.

## 9. 실제 운영 배치 예시

### 예시 1: 사내 서비스에 직접 연동

- 각 서비스가 Portfolio Log Collector API를 직접 호출
- 가장 단순함
- 소규모 프로젝트나 데모에 적합

### 예시 2: API Gateway 뒤에 배치

- 여러 서비스가 내부 네트워크를 통해 Collector 호출
- 운영 환경에서 더 일반적

### 예시 3: 로그 수집 전용 어댑터 라이브러리 제공

- 각 서비스에 공통 `portfolio-log-client` 라이브러리를 배포
- 공통 포맷 강제 가능
- 실제 서비스 확장 시 가장 좋음

## 10. 추천 연동 순서

처음부터 모든 서비스에 붙이지 말고 아래 순서로 붙이는 게 좋습니다.

1. 가장 중요한 서비스 1개 선택
   - 예: `payment-api`
2. ERROR 로그만 먼저 보냄
3. Kibana에서 에러율과 Top N 확인
4. 효과가 확인되면 `order-api`, `user-api`로 확장

## 11. 이 시스템을 실서비스에서 어떻게 쓰나

운영자는 보통 이렇게 씁니다.

1. Kibana 대시보드 열기
2. 특정 서비스 에러율 이상 감지
3. Top N 에러 메시지 확인
4. 원시 로그에서 traceId, path, host 확인
5. 실제 애플리케이션 문제 구간으로 들어가기

즉, 이 시스템은 APM 전체 대체재라기보다 아래 역할에 강합니다.

- 로그 기반 운영 관제
- 장애 초기 탐지
- 장애 범위 축소
- 원시 로그 드릴다운

## 12. 다음에 붙이면 좋은 것

실서비스 확장을 생각하면 다음이 자연스럽습니다.

- 인증 토큰 또는 내부망 보호
- 비동기 전송 클라이언트
- 재시도 정책
- 배치 전송
- 서비스 공통 SDK
- OpenTelemetry traceId 연동

## 13. 같이 보면 좋은 문서

- [README.md](/Users/kjw/IdeaProjects/portfolio-log/README.md)
- [docs/kibana-dashboard-setup.md](/Users/kjw/IdeaProjects/portfolio-log/docs/kibana-dashboard-setup.md)
- [docs/demo-scenarios.md](/Users/kjw/IdeaProjects/portfolio-log/docs/demo-scenarios.md)
