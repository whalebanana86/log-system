# Kibana 사용 가이드

이 문서는 현재 프로젝트에서 수집한 원시 로그와 집계 로그를 Kibana에서 실제로 어떻게 가져오고, 확인하고, 대시보드로 구성하는지 설명합니다.

목표는 아래 6개 패널을 만드는 것입니다.

- 서비스별 에러율 추이
- 서비스별 로그 수
- 서비스별 평균 응답시간
- 느린 API 찾기
- Top N 에러 메시지
- 최근 원시 ERROR 로그

## 포함된 자산

- [kibana/data-views.ndjson](/Users/kjw/IdeaProjects/portfolio-log/kibana/data-views.ndjson)
  - 원시 로그 데이터 뷰
  - 서비스 집계 데이터 뷰
  - 에러 집계 데이터 뷰
- [kibana/portfolio-log-dashboard.ndjson](/Users/kjw/IdeaProjects/portfolio-log/kibana/portfolio-log-dashboard.ndjson)
  - 데이터 뷰
  - 저장된 검색
  - 시각화
  - 대시보드
- [kibana/dashboard-spec.md](/Users/kjw/IdeaProjects/portfolio-log/kibana/dashboard-spec.md)
  - 대시보드 패널 명세

## 1. 사전 준비

아래가 먼저 되어 있어야 합니다.

1. `docker compose up --build`로 전체 스택이 실행 중이어야 한다
2. `POST /api/v1/logs`로 로그가 몇 건 이상 들어가 있어야 한다
3. Elasticsearch에 아래 인덱스가 생성되어 있어야 한다
   - `service-logs-*`
   - `service-log-aggregates-*`
   - `service-error-aggregates-*`

확인:

```bash
curl 'http://localhost:9200/_cat/indices?v'
```

## 2. Kibana 접속

브라우저에서 아래 주소로 접속합니다.

```text
http://localhost:5601
```

## 3. 데이터 뷰 가져오기

### 방법 A: 전체 대시보드 번들 import

가장 빠른 방법입니다.

1. `Stack Management`
2. `Saved Objects`
3. `Import`
4. [kibana/portfolio-log-dashboard.ndjson](/Users/kjw/IdeaProjects/portfolio-log/kibana/portfolio-log-dashboard.ndjson) 선택

이 방법을 쓰면:

- 데이터 뷰
- 시각화
- 저장된 검색
- 대시보드

가 한 번에 들어옵니다.

### 방법 A: 저장된 데이터 뷰 import

1. `Stack Management`
2. `Saved Objects`
3. `Import`
4. [kibana/data-views.ndjson](/Users/kjw/IdeaProjects/portfolio-log/kibana/data-views.ndjson) 선택

### 방법 B: 수동 생성

필요한 데이터 뷰는 3개입니다.

1. `Service Logs`
   - Index pattern: `service-logs-*`
   - Time field: `timestamp`

2. `Service Log Aggregates`
   - Index pattern: `service-log-aggregates-*`
   - Time field: `windowStart`

3. `Service Error Aggregates`
   - Index pattern: `service-error-aggregates-*`
   - Time field: `windowStart`

## 4. Discover에서 데이터 확인

대시보드를 만들기 전에 먼저 Discover에서 데이터가 실제로 보이는지 확인합니다.

### 원시 로그 확인

1. `Analytics`
2. `Discover`
3. 데이터 뷰를 `Service Logs`로 선택

확인할 필드:

- `timestamp`
- `service`
- `method`
- `version`
- `level`
- `message`
- `host`
- `traceId`
- `durationMs`
- `path`

### 집계 로그 확인

`Service Log Aggregates`에서 확인할 필드:

- `service`
- `windowStart`
- `windowEnd`
- `totalCount`
- `errorCount`
- `errorRate`
- `avgDurationMs`
- `maxDurationMs`
- `slowRequestCount`

`Service Error Aggregates`에서 확인할 필드:

- `service`
- `errorMessage`
- `windowStart`
- `windowEnd`
- `errorCount`

## 5. 대시보드 생성

1. `Analytics`
2. `Dashboard`
3. `Create dashboard`

대시보드 이름 추천:

```text
실시간 로그 운영 대시보드
```

## 6. 패널 1: 서비스별 에러율 추이

목적:

- 어떤 서비스의 에러율이 최근 몇 분 동안 치솟았는지 보기

구성:

1. `Create visualization`
2. 데이터 뷰: `Service Log Aggregates`
3. 차트 유형: `Line`

설정:

- X축: `windowStart`
- Y축: `Average of errorRate`
- Breakdown: `service`
- 시간 범위: 최근 15분

해석:

- 특정 서비스 선이 갑자기 올라가면 그 구간에 장애가 난 것

## 7. 패널 2: 서비스별 로그 수

목적:

- 서비스별 트래픽 또는 로그량 변화를 보기

구성:

1. 데이터 뷰: `Service Log Aggregates`
2. 차트 유형: `Bar`

설정:

- X축: `windowStart`
- Y축: `Sum of totalCount`
- Breakdown: `service`
- 시간 범위: 최근 15분

해석:

- 특정 서비스 로그 수가 급증하면 부하 증가 또는 에러 폭주일 수 있음

## 8. 패널 3: Top N 에러 메시지

목적:

- 현재 가장 많이 발생하는 에러가 무엇인지 보기

구성:

1. 데이터 뷰: `Service Error Aggregates`
2. 차트 유형: `Horizontal bar`

설정:

- Y축: `Top values of errorMessage`
- X축: `Sum of errorCount`
- 필터: 최근 15분
- 정렬: `errorCount` 내림차순

원하면 필터 추가:

- `service : "payment-api"`

해석:

- 가장 긴 막대가 현재 운영상 가장 큰 문제

## 9. 패널 4: 서비스별 평균 응답시간

목적:

- 에러가 없어도 느려진 서비스를 찾기

구성:

1. 데이터 뷰: `Service Log Aggregates`
2. 차트 유형: `Line`

설정:

- X축: `windowStart`
- Y축: `Average of avgDurationMs`
- Breakdown: `service`
- 필터: 최근 15분

해석:

- 성공 요청이 많아도 특정 서비스의 응답 시간이 올라가면 바로 보임

## 10. 패널 5: 느린 API 찾기

목적:

- 어떤 API 경로가 느린지 찾기

구성:

1. 데이터 뷰: `Service Logs`
2. 차트 유형: `Horizontal bar`

설정:

- Y축: `Top values of path`
- X축: `Average of durationMs`
- Breakdown: `service`
- 필터 예시:
  - `durationMs >= 1000`
  - 또는 `level : "INFO" OR level : "ERROR"`

해석:

- 평균 응답시간이 높은 경로를 바로 찾을 수 있음

## 11. 패널 6: 최근 원시 ERROR 로그

목적:

- 집계에서 이상 징후를 본 뒤 실제 로그 본문으로 바로 내려가기

구성:

1. 데이터 뷰: `Service Logs`
2. 차트 유형: `Table`

추천 컬럼:

- `timestamp`
- `service`
- `method`
- `level`
- `message`
- `host`
- `traceId`
- `durationMs`
- `path`

필터:

```text
level : "ERROR"
```

해석:

- 어떤 서비스에서 어떤 메시지가 실제로 터졌는지 바로 확인 가능

## 12. 추천 레이아웃

위에서 아래 순서로 배치하면 보기 좋습니다.

1. 상단 좌측: 서비스별 에러율 추이
2. 상단 우측: 서비스별 로그 수
3. 중단 좌측: 서비스별 평균 응답시간
4. 중단 우측: Top N 에러 메시지
5. 하단 좌측: 느린 API 찾기
6. 하단 우측: 최근 원시 ERROR 로그

## 13. 실제 운영에서 보는 순서

대시보드는 아래 순서로 읽으면 됩니다.

1. 에러율 패널에서 이상 서비스 확인
2. 로그 수 패널에서 트래픽 변화 확인
3. 평균 응답시간 패널에서 느려진 서비스 확인
4. 느린 API 패널에서 어느 경로가 느린지 확인
5. Top N 에러 메시지에서 대표 장애 메시지 확인
6. 원시 ERROR 로그 테이블에서 실제 로그 본문 확인

즉:

- 집계는 "어디가 이상한가"
- 원시는 "왜 이상한가"

## 12. 자주 생기는 문제

### 데이터 뷰는 있는데 Discover에 아무것도 안 보임

확인:

1. 앱에 실제 로그를 넣었는지
2. Elasticsearch 인덱스가 생성됐는지
3. Kibana 시간 범위가 너무 좁지 않은지

### 집계 패널만 비어 있음

확인:

1. `service-log-aggregates-*` 인덱스가 있는지
2. `service-error-aggregates-*` 인덱스가 있는지
3. Kafka Streams가 집계 토픽에 메시지를 쓰고 있는지

### 원시 로그는 보이는데 에러율이 0으로만 보임

원인:

- ERROR 레벨 로그가 아직 안 들어온 상태일 가능성이 큼

## 13. 같이 보면 좋은 파일

- [kibana/dashboard-spec.md](/Users/kjw/IdeaProjects/portfolio-log/kibana/dashboard-spec.md)
- [README.md](/Users/kjw/IdeaProjects/portfolio-log/README.md)
