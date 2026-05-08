# 스택 구성과 각 서비스 역할

이 문서는 Docker Compose로 실행되는 전체 스택과 각 컨테이너가 담당하는 역할을 설명합니다.

## 전체 구성

현재 스택은 아래 7개 요소로 구성됩니다.

1. `portfolio-log-app`
2. `portfolio-log-zookeeper`
3. `portfolio-log-kafka`
4. `portfolio-log-kafka-ui`
5. `portfolio-log-elasticsearch`
6. `portfolio-log-kibana`
7. `portfolio-log-elasticsearch-setup`

## 데이터 흐름

1. 로그 생산자가 Collector API 또는 Kafka 토픽으로 로그를 보냅니다.
2. 앱이 원시 로그를 Kafka `service-logs` 토픽에 발행합니다.
3. 앱 내부 consumer가 원시 로그를 Elasticsearch `service-logs-*` 인덱스에 저장합니다.
4. Kafka Streams가 원시 로그를 읽어 분 단위 집계를 수행합니다.
5. 집계 결과를 아래 토픽에 발행합니다.
   - `service-log-aggregates`
   - `service-error-aggregates`
6. 앱 내부 aggregate consumer가 집계 결과를 Elasticsearch 집계 인덱스에 저장합니다.
7. Kibana가 Elasticsearch를 조회해 Discover와 Dashboard를 제공합니다.

## 컨테이너별 설명

### 1. `portfolio-log-app`

Spring Boot 애플리케이션입니다.

역할:

- `/api/v1/logs` 수집 API 제공
- 원시 로그를 Kafka `service-logs` 토픽에 발행
- Kafka에서 원시 로그 소비 후 Elasticsearch 저장
- Kafka Streams 기반 집계 수행
- 집계 토픽 소비 후 Elasticsearch 집계 인덱스 저장

포트:

- 내부 `8080`
- 호스트 `8082`

### 2. `portfolio-log-zookeeper`

Kafka 브로커 조정용 Zookeeper입니다.

역할:

- Kafka 브로커 메타데이터 관리
- 단일 브로커 환경 지원

포트:

- `2181`

### 3. `portfolio-log-kafka`

메시지 브로커입니다.

역할:

- 원시 로그 토픽 저장
- 집계 토픽 저장
- 비동기 버퍼 역할

주요 토픽:

- `service-logs`
- `service-log-aggregates`
- `service-error-aggregates`

포트:

- `9092`: 호스트 접속용
- `29092`: 컨테이너 내부 통신용

### 4. `portfolio-log-kafka-ui`

Kafka 관찰용 UI입니다.

역할:

- 토픽 목록 조회
- 메시지 확인
- consumer group 상태 확인

포트:

- `8081`

### 5. `portfolio-log-elasticsearch`

검색 및 조회 저장소입니다.

역할:

- 원시 로그 인덱스 저장
- 집계 인덱스 저장
- Kibana 검색 대상 제공
- ILM 정책에 따라 오래된 인덱스 자동 정리

주요 인덱스:

- `service-logs-*`
- `service-log-aggregates-*`
- `service-error-aggregates-*`

포트:

- `9200`

### 6. `portfolio-log-kibana`

시각화와 분석 UI입니다.

역할:

- Discover
- Dashboard
- 데이터 뷰 관리
- 운영 지표 시각화

포트:

- `5601`

### 7. `portfolio-log-elasticsearch-setup`

초기화 전용 one-shot 컨테이너입니다.

역할:

- Elasticsearch ILM 정책 등록
- 인덱스 템플릿 등록
- 새 인덱스 생성 시 자동으로 보관 정책이 붙도록 준비

## 저장 전략

### Kafka

- 역할: 중간 버퍼
- 저장 위치: Docker volume `kafka-data`
- 기본 retention:
  - 24시간
  - 1GB
  - 세그먼트 256MB

### Zookeeper

- 역할: Kafka 클러스터 메타데이터 유지
- 저장 위치:
  - Docker volume `zookeeper-data`
  - Docker volume `zookeeper-log`

Kafka 브로커 데이터만 남고 Zookeeper 메타데이터가 초기화되면 cluster ID mismatch가 발생할 수 있습니다.
이 프로젝트는 그 문제를 막기 위해 Zookeeper도 영속 볼륨을 사용합니다.

### Elasticsearch

- 역할: 실제 검색/분석 저장소
- 저장 위치: Docker volume `elasticsearch-data`
- 기본 ILM:
  - `service-logs-*`: 7일
  - `service-log-aggregates-*`: 30일
  - `service-error-aggregates-*`: 30일

## 같이 보면 좋은 문서

- [README.md](/Users/kjw/IdeaProjects/portfolio-log/README.md)
- [docs/kibana-dashboard-setup.md](/Users/kjw/IdeaProjects/portfolio-log/docs/kibana-dashboard-setup.md)
- [docs/real-service-integration.md](/Users/kjw/IdeaProjects/portfolio-log/docs/real-service-integration.md)
