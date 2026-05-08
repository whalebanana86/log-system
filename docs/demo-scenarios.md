# 장애 분석 데모 시나리오

이 문서는 현재 시스템을 실제 발표나 시연에서 어떻게 보여줄지 정리한 데모 플로우입니다.

핵심은 단순합니다.

- 로그를 넣는다
- 이상 징후를 대시보드에서 본다
- 원시 로그로 내려가서 원인을 좁힌다

아래 3개 시나리오를 준비해두면 시연이 쉬워집니다.

## 시나리오 1: 결제 서비스 타임아웃 급증

### 상황

- `payment-api`가 외부 PG 연동 지연으로 타임아웃 발생
- 같은 에러 메시지가 짧은 시간에 반복 발생

### 넣을 로그 예시

- 정상 로그 몇 건
- `payment-api`, `ERROR`, `Payment timeout`

### 기대 변화

1. `service-logs-*`에 ERROR 원시 로그가 쌓임
2. `service-log-aggregates-*`에서 `payment-api`의 `errorRate` 상승
3. `service-error-aggregates-*`에서 `Payment timeout`이 Top N 상위로 올라감

### 발표 멘트 흐름

1. "지금 결제 서비스에서 문제가 생겼습니다."
2. "에러율 그래프를 보면 `payment-api`만 튀고 있습니다."
3. "Top N 에러를 보면 `Payment timeout`이 가장 많이 발생합니다."
4. "원시 로그로 내려가면 `/payments/approve` 경로에서 반복되고 있습니다."

### 의미

- 대시보드로 이상 징후 감지
- 원시 로그로 즉시 드릴다운

## 시나리오 2: 특정 서비스의 500 에러 급증

### 상황

- `order-api` 배포 직후 특정 경로에서 500 발생

### 넣을 로그 예시

- `service=order-api`
- `level=ERROR`
- `message=Order creation failed`
- `statusCode=500`
- `path=/orders`

### 기대 변화

1. `order-api` 에러율이 상승
2. `Order creation failed`가 상위 에러 메시지로 등장
3. 원시 로그 테이블에서 `statusCode=500`과 `/orders` 경로가 반복됨

### 발표 멘트 흐름

1. "배포 이후 주문 생성에서 장애가 났다고 가정합니다."
2. "서비스별 에러율에서 `order-api`만 튀는 걸 바로 볼 수 있습니다."
3. "Top N 에러에서 `Order creation failed`가 상단에 보입니다."
4. "원시 로그를 열면 `/orders`와 500이 반복되는 걸 확인할 수 있습니다."

### 의미

- 배포 장애 탐지
- 장애 범위 식별

## 시나리오 3: 트래픽 급증과 에러율 비교

### 상황

- `user-api`로 평소보다 훨씬 많은 요청이 들어옴
- 하지만 에러율은 안정적

### 넣을 로그 예시

- `user-api`, `INFO`, `User profile requested`
- 같은 로그를 다량 전송

### 기대 변화

1. 서비스별 로그 수 패널에서 `user-api`가 급증
2. 서비스별 에러율 패널은 안정적
3. Top N 에러 메시지는 큰 변화 없음

### 발표 멘트 흐름

1. "트래픽이 급증했지만 장애는 아니라는 상황입니다."
2. "로그 수 패널에서는 `user-api`가 크게 올라갑니다."
3. "하지만 에러율은 그대로라서 운영자는 부하 증가와 장애를 구분할 수 있습니다."

### 의미

- 단순 트래픽 증가와 실제 장애를 구분할 수 있음

## 데모 진행 순서

발표에서는 아래 순서가 가장 깔끔합니다.

1. 전체 아키텍처를 20초 정도 설명
2. 로그 1건 넣어서 원시 로그가 들어오는 것 확인
3. 장애 시나리오 로그 여러 건 넣기
4. 에러율 패널 확인
5. Top N 에러 메시지 확인
6. 원시 로그 테이블에서 실제 메시지 확인

## 데모 전에 준비할 것

### 1. 스택 기동

```bash
docker compose up --build
```

### 2. Kibana 데이터 뷰 import

- `kibana/data-views.ndjson`

### 3. 시간 범위 설정

Kibana에서 시간 범위를 넉넉하게 `최근 15분` 또는 `최근 1시간`으로 둡니다.

### 4. 샘플 로그 전송 스크립트 준비

같은 요청을 여러 번 보내는 방식으로 시나리오를 연출하면 됩니다.

예시:

```bash
for i in {1..20}; do
  curl -X POST http://localhost:8082/api/v1/logs \
    -H 'Content-Type: application/json' \
    -d '{
      "timestamp": "2026-04-17T10:15:30Z",
      "service": "payment-api",
      "level": "ERROR",
      "message": "Payment timeout",
      "traceId": "trace-'$i'",
      "spanId": "span-'$i'",
      "host": "payment-api-1",
      "environment": "prod",
      "statusCode": 500,
      "path": "/payments/approve",
      "metadata": {
        "region": "ap-northeast-2"
      }
    }'
done
```

## 발표 포인트

이 시스템의 핵심 가치는 아래 문장으로 설명하면 됩니다.

"우리는 로그를 단순 저장하는 것이 아니라, 운영자가 지금 무엇이 깨지고 있는지 몇 초 안에 볼 수 있게 만들었다."

## 같이 보면 좋은 문서

- [docs/kibana-dashboard-setup.md](/Users/kjw/IdeaProjects/portfolio-log/docs/kibana-dashboard-setup.md)
- [README.md](/Users/kjw/IdeaProjects/portfolio-log/README.md)
