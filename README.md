# Portfolio Log

대용량 서비스 로그를 Kafka와 Elasticsearch 기반으로 수집, 저장, 집계, 시각화하는 로그 분석 시스템입니다.

## 무엇을 하는 서비스인가

이 프로젝트는 단순 로그 저장소가 아닙니다.

애플리케이션 로그를 받아서:

1. Kafka에 원시 로그를 적재하고
2. Elasticsearch에 원시 로그를 저장하고
3. Kafka Streams로 분 단위 집계를 만들고
4. Kibana에서 운영 지표와 원시 로그를 함께 볼 수 있게 합니다

즉, 목적은 "지금 어떤 서비스가 깨지고 있는지 빠르게 알 수 있게 하는 것"입니다.

## 사용 기술

- Java 21
- Spring Boot 4
- Apache Kafka
- Kafka Streams
- Elasticsearch
- Kibana
- Docker Compose

## 핵심 로직

로그 흐름은 아래 순서로 동작합니다.

1. 로그 생산자가 Collector API 또는 Kafka 토픽으로 로그를 보냅니다
2. 앱이 원시 로그를 Kafka `service-logs` 토픽에 발행합니다
3. 원시 로그 consumer가 Elasticsearch `service-logs-*` 인덱스에 저장합니다
4. Kafka Streams가 원시 로그를 읽어 서비스별 집계를 만듭니다
5. 집계 결과를 아래 토픽에 발행합니다
   - `service-log-aggregates`
   - `service-error-aggregates`
6. aggregate consumer가 Elasticsearch 집계 인덱스에 저장합니다
7. Kibana에서 원시 로그와 집계 데이터를 조회합니다

## 아키텍처 요약

```text
log producer
  -> Kafka(service-logs)
    -> raw consumer -> Elasticsearch(service-logs-*)
    -> Kafka Streams
      -> Kafka(service-log-aggregates, service-error-aggregates)
        -> aggregate consumer -> Elasticsearch(aggregate indices)
          -> Kibana
```

## 문서

- 아키텍처 설명: [ARCHITECTURE.md](/Users/kjw/IdeaProjects/portfolio-log/ARCHITECTURE.md)
- 스택 구성과 각 컨테이너 역할: [docs/stack-services.md](/Users/kjw/IdeaProjects/portfolio-log/docs/stack-services.md)
- 실행 및 운영 가이드: [docs/operations.md](/Users/kjw/IdeaProjects/portfolio-log/docs/operations.md)
- Kibana 사용 가이드: [docs/kibana-dashboard-setup.md](/Users/kjw/IdeaProjects/portfolio-log/docs/kibana-dashboard-setup.md)
- 실제 서비스 연동 가이드: [docs/real-service-integration.md](/Users/kjw/IdeaProjects/portfolio-log/docs/real-service-integration.md)
- 장애 분석 데모 시나리오: [docs/demo-scenarios.md](/Users/kjw/IdeaProjects/portfolio-log/docs/demo-scenarios.md)

## 문서 읽는 순서

처음 보는 사람이라면 아래 순서로 읽는 게 가장 빠릅니다.

1. [README.md](/Users/kjw/IdeaProjects/portfolio-log/README.md)
   - 서비스 목적, 기술 스택, 전체 흐름 파악
2. [ARCHITECTURE.md](/Users/kjw/IdeaProjects/portfolio-log/ARCHITECTURE.md)
   - 계층 구조, 데이터 흐름, 저장 전략, 설계 이유 파악
3. [docs/stack-services.md](/Users/kjw/IdeaProjects/portfolio-log/docs/stack-services.md)
   - 각 컨테이너와 저장소가 무슨 역할을 하는지 이해
4. [docs/operations.md](/Users/kjw/IdeaProjects/portfolio-log/docs/operations.md)
   - 실행 방법, 저장 정책, 운영 확인 명령 파악
5. [docs/kibana-dashboard-setup.md](/Users/kjw/IdeaProjects/portfolio-log/docs/kibana-dashboard-setup.md)
   - Kibana에서 실제로 어떻게 보는지 이해
6. [docs/real-service-integration.md](/Users/kjw/IdeaProjects/portfolio-log/docs/real-service-integration.md)
   - 실제 서비스와 어떻게 연결할지 확인
7. [docs/demo-scenarios.md](/Users/kjw/IdeaProjects/portfolio-log/docs/demo-scenarios.md)
   - 발표나 시연 흐름 준비

상황별 추천 순서:

- 실행부터 하고 싶으면: `README -> operations -> kibana-dashboard-setup`
- 구조부터 이해하고 싶으면: `README -> ARCHITECTURE -> stack-services -> operations`
- 실서비스 연동이 목적이면: `README -> ARCHITECTURE -> real-service-integration`

## 실행

```bash
docker compose up --build
```

접속 주소:

- API: `http://localhost:8082`
- Kafka UI: `http://localhost:8081`
- Kibana: `http://localhost:5601`
- Elasticsearch: `http://localhost:9200`
