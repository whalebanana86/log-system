# Architecture

## 개요

이 프로젝트는 서비스 로그를 실시간으로 수집하고, 운영 지표로 집계하고, 검색 가능한 형태로 저장하는 로그 분석 시스템입니다.

핵심 목표는 두 가지입니다.

1. 원시 로그를 잃지 않고 저장할 것
2. 운영자가 에러율, 응답시간, 상위 에러를 빠르게 확인할 수 있을 것

그래서 파이프라인을 `수집`, `버퍼링`, `집계`, `저장`, `시각화`로 분리했습니다.

## 전체 흐름

```text
log producer
  -> Collector API or Kafka producer
    -> Kafka(service-logs)
      -> raw log consumer
        -> Elasticsearch(service-logs-*)
      -> Kafka Streams aggregation
        -> Kafka(service-log-aggregates)
        -> Kafka(service-error-aggregates)
          -> aggregate consumer
            -> Elasticsearch(service-log-aggregates-*)
            -> Elasticsearch(service-error-aggregates-*)
              -> Kibana
```

## 계층 구조

코드는 클린 아키텍처 기준으로 나눴습니다.

- `adapter`
  - 외부 입출력 계층입니다
  - HTTP Controller, Kafka Consumer, Elasticsearch Adapter가 여기에 있습니다
- `application`
  - 유스케이스 계층입니다
  - 수집, 저장, 집계 저장 같은 애플리케이션 흐름을 담당합니다
- `domain`
  - 핵심 모델 계층입니다
  - `LogEvent`, `ServiceLogMetrics`, `ErrorLogMetrics` 같은 비즈니스 데이터가 여기에 있습니다
- `config`
  - Spring, Kafka, Streams, Jackson 같은 인프라 설정이 들어 있습니다

이렇게 나눈 이유는 Kafka, Elasticsearch, HTTP 같은 기술 선택이 바뀌어도 핵심 흐름을 유지하기 위해서입니다.

## 패키지 구조

현재 주요 패키지는 아래처럼 구성되어 있습니다.

```text
src/main/java/org/example/portfoliolog
├── PortfolioLogApplication.java
├── adapter
│   ├── in
│   │   ├── kafka
│   │   │   ├── KafkaAggregateMetricsConsumer.java
│   │   │   └── KafkaLogEventConsumer.java
│   │   └── web
│   │       └── LogCollectionController.java
│   └── out
│       ├── elasticsearch
│       │   ├── ElasticsearchErrorLogMetricsDocument.java
│       │   ├── ElasticsearchErrorLogMetricsStore.java
│       │   ├── ElasticsearchLogDocument.java
│       │   ├── ElasticsearchLogEventStore.java
│       │   ├── ElasticsearchServiceLogMetricsDocument.java
│       │   └── ElasticsearchServiceLogMetricsStore.java
│       ├── kafka
│       │   ├── JacksonSerde.java
│       │   ├── JsonObjectDeserializer.java
│       │   ├── JsonObjectSerializer.java
│       │   ├── KafkaErrorLogMetricsPayload.java
│       │   ├── KafkaLogEventPayload.java
│       │   ├── KafkaLogEventPublisher.java
│       │   └── KafkaServiceLogMetricsPayload.java
│       └── memory
│           ├── InMemoryErrorLogMetricsStore.java
│           ├── InMemoryLogEventStore.java
│           ├── InMemoryServiceLogMetricsStore.java
│           └── LoggingLogEventPublisher.java
├── application
│   ├── port
│   │   ├── in
│   │   │   ├── CollectLogCommand.java
│   │   │   ├── CollectLogResult.java
│   │   │   ├── CollectLogUseCase.java
│   │   │   ├── StoreErrorLogMetricsUseCase.java
│   │   │   ├── StoreLogEventUseCase.java
│   │   │   └── StoreServiceLogMetricsUseCase.java
│   │   └── out
│   │       ├── ErrorLogMetricsStore.java
│   │       ├── LogEventPublisher.java
│   │       ├── LogEventStore.java
│   │       └── ServiceLogMetricsStore.java
│   └── service
│       ├── CollectLogService.java
│       ├── StoreErrorLogMetricsService.java
│       ├── StoreLogEventService.java
│       └── StoreServiceLogMetricsService.java
├── config
│   ├── AppConfig.java
│   ├── KafkaConfig.java
│   └── KafkaStreamsTopologyConfig.java
└── domain
    ├── log
    │   ├── LogEvent.java
    │   └── LogLevel.java
    └── metrics
        ├── ErrorLogMetrics.java
        ├── ServiceLogMetrics.java
        └── ServiceLogMetricsAggregate.java
```

## 코드 읽는 순서

처음 코드를 볼 때는 아래 순서가 가장 빠릅니다.

1. `config`
   - 시스템이 어떤 빈과 토폴로지로 묶이는지 먼저 봅니다
   - 시작 파일:
     - `config/KafkaConfig.java`
     - `config/KafkaStreamsTopologyConfig.java`
2. `domain`
   - 이 시스템이 무엇을 데이터 단위로 다루는지 봅니다
   - 시작 파일:
     - `domain/log/LogEvent.java`
     - `domain/metrics/ServiceLogMetrics.java`
     - `domain/metrics/ErrorLogMetrics.java`
3. `application`
   - 실제 유스케이스 흐름이 어떻게 이어지는지 봅니다
   - 시작 파일:
     - `application/service/CollectLogService.java`
     - `application/service/StoreLogEventService.java`
4. `adapter/in`
   - 외부 입력이 어떻게 유스케이스로 들어오는지 봅니다
   - 시작 파일:
     - `adapter/in/web/LogCollectionController.java`
     - `adapter/in/kafka/KafkaLogEventConsumer.java`
     - `adapter/in/kafka/KafkaAggregateMetricsConsumer.java`
5. `adapter/out`
   - Kafka 발행, Elasticsearch 저장, 테스트용 인메모리 저장소를 봅니다
   - 시작 파일:
     - `adapter/out/kafka/KafkaLogEventPublisher.java`
     - `adapter/out/elasticsearch/ElasticsearchLogEventStore.java`

## 요청별로 어디를 보면 되는가

상황에 따라 먼저 열어야 할 파일도 다릅니다.

- HTTP로 들어온 로그가 어디서 Kafka로 가는지 보고 싶으면
  - `adapter/in/web/LogCollectionController.java`
  - `application/service/CollectLogService.java`
  - `adapter/out/kafka/KafkaLogEventPublisher.java`
- Kafka에서 Elasticsearch 원시 로그 저장까지 보고 싶으면
  - `adapter/in/kafka/KafkaLogEventConsumer.java`
  - `application/service/StoreLogEventService.java`
  - `adapter/out/elasticsearch/ElasticsearchLogEventStore.java`
- 서비스별 에러율과 응답시간 집계가 어떻게 만들어지는지 보고 싶으면
  - `config/KafkaStreamsTopologyConfig.java`
  - `domain/metrics/ServiceLogMetricsAggregate.java`
  - `adapter/out/kafka/KafkaServiceLogMetricsPayload.java`
- 집계 결과가 Elasticsearch에 어떻게 저장되는지 보고 싶으면
  - `adapter/in/kafka/KafkaAggregateMetricsConsumer.java`
  - `application/service/StoreServiceLogMetricsService.java`
  - `application/service/StoreErrorLogMetricsService.java`
  - `adapter/out/elasticsearch/ElasticsearchServiceLogMetricsStore.java`
  - `adapter/out/elasticsearch/ElasticsearchErrorLogMetricsStore.java`

## 주요 컴포넌트

### 1. Log Producer

로그를 만드는 주체입니다.

- Collector API를 호출할 수 있습니다
- 또는 Kafka `service-logs` 토픽으로 직접 발행할 수 있습니다

모놀리스 환경에서는 Kafka 직접 발행이 더 단순할 수 있고, 외부 서비스 수집이나 포맷 검증이 필요하면 Collector API 방식이 유리합니다.

### 2. Collector API

HTTP 기반 수집 진입점입니다.

- 요청 검증
- 로그 스키마 정규화
- 수집 시각 부여
- Kafka 발행

여기서 바로 Elasticsearch에 저장하지 않는 이유는 수집 지연을 줄이고, 저장 실패가 수집 API 응답 시간에 직접 영향을 주지 않게 하기 위해서입니다.

### 3. Kafka

Kafka는 이 시스템의 버퍼 계층입니다.

역할:

- 원시 로그를 일단 안전하게 받아 둠
- 수집과 저장을 분리함
- 집계 스트림이 같은 데이터를 다시 읽을 수 있게 함

Kafka를 둔 이유는 트래픽이 순간적으로 몰려도 수집 API와 저장 계층을 느슨하게 연결할 수 있기 때문입니다.

현재 주요 토픽:

- `service-logs`
  - 원시 로그
- `service-log-aggregates`
  - 서비스별 집계 결과
- `service-error-aggregates`
  - 에러 메시지별 집계 결과

## 4. Raw Log Consumer

원시 로그 consumer는 `service-logs` 토픽을 읽고 Elasticsearch 원시 로그 인덱스에 저장합니다.

저장 시 날짜별 인덱스를 사용합니다.

- `service-logs-yyyy.MM.dd`

이 방식을 택한 이유:

- 하루 단위 보관 정책 적용이 단순함
- 특정 날짜 장애 분석이 쉬움
- 인덱스 크기 관리가 쉬움

## 5. Kafka Streams Aggregation

Kafka Streams는 원시 로그를 운영 지표로 변환합니다.

현재 분 단위 집계를 만듭니다.

- 서비스별 전체 로그 수
- 서비스별 에러 수
- 서비스별 에러율
- 서비스별 평균 응답시간
- 서비스별 최대 응답시간
- 서비스별 느린 요청 수
- 서비스별 상위 에러 메시지

집계 단위를 1분 윈도우로 둔 이유는 대시보드에서 실시간성은 유지하면서도 데이터 노이즈를 줄이기 위해서입니다.

### 성능 관련 필드

로그 스키마에는 운영 분석을 위해 아래 필드를 포함합니다.

- `statusCode`
- `method`
- `path`
- `durationMs`
- `host`
- `version`
- `environment`

에러만 보는 시스템으로 두지 않은 이유는 실제 운영에서는 "실패"보다 "느려짐"이 먼저 나타나는 경우가 많기 때문입니다.

## 6. Aggregate Consumer

Streams가 만든 집계 메시지를 Elasticsearch에 저장합니다.

저장 인덱스:

- `service-log-aggregates-*`
- `service-error-aggregates-*`

원시 로그와 집계 로그를 따로 두는 이유:

- Discover 검색과 대시보드 조회 목적이 다름
- 집계 인덱스는 차트 조회가 빠른 구조여야 함
- 원시 로그 인덱스는 상세 문맥 조회가 중요함

## 7. Elasticsearch

Elasticsearch는 최종 조회 저장소입니다.

역할:

- 원시 로그 검색
- 집계 지표 조회
- Kibana 시각화 데이터 소스 제공

Kafka와 차이:

- Kafka는 중간 버퍼
- Elasticsearch는 조회 저장소

즉 Kafka에는 짧은 retention을 두고, 실제 검색과 분석은 Elasticsearch에서 수행합니다.

## 8. Kibana

Kibana는 운영 관제 화면입니다.

현재 대시보드에서 확인하는 핵심 항목:

- 서비스별 에러율 추이
- 서비스별 로그 수
- 서비스별 평균 응답시간
- 느린 API 후보
- Top N 에러 메시지
- 최근 원시 ERROR 로그

사용 흐름은 보통 이렇습니다.

1. 대시보드에서 이상 징후를 찾는다
2. 상위 에러나 응답시간 급등 서비스를 확인한다
3. Discover에서 원시 로그로 내려가 상세 원인을 본다

## 데이터 모델

### LogEvent

원시 로그의 표준 모델입니다.

주요 필드:

- `eventId`
- `timestamp`
- `service`
- `method`
- `version`
- `level`
- `message`
- `traceId`
- `spanId`
- `host`
- `environment`
- `statusCode`
- `durationMs`
- `path`
- `metadata`
- `collectedAt`

`timestamp`와 `collectedAt`를 분리한 이유는 서비스가 기록한 시각과 실제 수집 시각을 구분하기 위해서입니다.

### ServiceLogMetrics

서비스 단위 운영 지표입니다.

주요 필드:

- `totalCount`
- `errorCount`
- `errorRate`
- `avgDurationMs`
- `maxDurationMs`
- `slowRequestCount`

### ErrorLogMetrics

서비스별 상위 에러 메시지 집계입니다.

주요 필드:

- `service`
- `message`
- `errorCount`
- `windowStart`
- `windowEnd`

## 저장 정책

### Kafka

Kafka는 무한 저장소가 아니라 버퍼로 사용합니다.

- 기본 retention: 24시간
- 기본 최대 로그 크기: 1GB

즉 오래 보관은 Elasticsearch가 맡고, Kafka는 재처리와 완충 역할만 합니다.

### Elasticsearch

Elasticsearch에는 ILM 정책을 적용합니다.

- `service-logs-*`: 7일 후 삭제
- `service-log-aggregates-*`: 30일 후 삭제
- `service-error-aggregates-*`: 30일 후 삭제

원시 로그는 용량이 크기 때문에 더 짧게, 집계 로그는 추세 확인을 위해 더 길게 가져갑니다.

## 왜 이런 구조로 했는가

이 구조를 택한 이유는 아래와 같습니다.

1. 수집과 저장을 분리해서 스파이크에 강하게 만들기 위해
2. 원시 로그와 운영 지표를 동시에 다루기 위해
3. Kibana에서 바로 쓸 수 있는 집계 데이터를 만들기 위해
4. 저장소와 수집 방식이 바뀌어도 핵심 로직을 유지하기 위해
5. 모놀리스에서 시작해도 이후 멀티서비스 구조로 확장 가능하게 하기 위해

## 현재 한계

현재 포함하지 않은 범위도 분명합니다.

- 알림 시스템
- 분산 트레이싱 수준의 end-to-end 추적
- 멀티 테넌시
- 장기 아카이빙
- 복잡한 권한 관리

즉 지금 버전은 "운영용 로그 수집 및 실시간 분석 시스템"에 집중한 범위입니다.
