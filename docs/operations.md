# 실행과 운영 가이드

이 문서는 실행, 중지, 확인 명령과 저장 정책을 정리합니다.

## 실행

```bash
docker compose up --build
```

초기 기동 시:

- 앱 빌드
- Elasticsearch 기동
- `elasticsearch-setup` 컨테이너가 ILM 정책/템플릿 등록
- Kafka, Kibana, Kafka UI 기동

## 접속 주소

- API: `http://localhost:8082`
- Kafka UI: `http://localhost:8081`
- Kibana: `http://localhost:5601`
- Elasticsearch: `http://localhost:9200`

## 중지

```bash
docker compose down
```

일반적인 테스트 반복에서는 이 명령만 사용하면 됩니다.
Kafka와 Zookeeper 메타데이터가 named volume에 유지되므로 `down` 후 `up`을 반복해도 cluster ID가 바뀌지 않습니다.

볼륨까지 제거:

```bash
docker compose down -v
```

이 명령은 Kafka, Zookeeper, Elasticsearch 데이터를 전부 초기화합니다.
완전 초기화가 필요할 때만 사용해야 합니다.

## Kafka 저장 정책

Kafka는 중간 버퍼입니다.

기본 정책:

- 24시간 보관
- 최대 1GB
- 세그먼트 256MB

의미:

- 메시지를 무한정 쌓지 않음
- 적체 흡수와 재처리용 저장소
- 장기 보관은 Elasticsearch 담당

## Elasticsearch 보관 정책

Elasticsearch는 실제 검색/조회 저장소입니다.

기본 ILM:

- `service-logs-*`: 7일 후 삭제
- `service-log-aggregates-*`: 30일 후 삭제
- `service-error-aggregates-*`: 30일 후 삭제

## 확인 명령

### 컨테이너 상태

```bash
docker compose ps
```

### 앱 로그

```bash
docker compose logs app --tail=200
```

### Kafka UI

브라우저에서 `http://localhost:8081`

### Elasticsearch 인덱스

```bash
curl 'http://localhost:9200/_cat/indices?v'
```

### ILM 정책

```bash
curl 'http://localhost:9200/_ilm/policy?pretty'
```

### 인덱스 템플릿

```bash
curl 'http://localhost:9200/_index_template?pretty'
```

### ILM 상태

```bash
curl 'http://localhost:9200/service-logs-*/_ilm/explain?pretty'
```

## 트러블슈팅 기본 순서

1. `docker compose ps`
2. `docker compose logs app --tail=200`
3. Kafka UI에서 토픽 메시지 확인
4. Elasticsearch 인덱스 확인
5. Kibana 시간 범위 확인

## Kafka cluster ID mismatch 복구

에러 예시:

```text
InconsistentClusterIdException
```

원인:

- Kafka 데이터 볼륨은 남아 있는데 Zookeeper 메타데이터만 초기화된 경우
- 과거에 `docker compose down -v` 또는 일부 볼륨만 따로 삭제한 경우

복구:

```bash
docker compose down -v
docker compose up --build
```

주의:

- 이제는 `docker compose down`만 반복 사용하면 같은 문제가 다시 나지 않아야 합니다.
- 전체 초기화가 필요하지 않다면 `down -v`를 습관적으로 쓰면 안 됩니다.

## 같이 보면 좋은 문서

- [docs/stack-services.md](/Users/kjw/IdeaProjects/portfolio-log/docs/stack-services.md)
- [docs/kibana-dashboard-setup.md](/Users/kjw/IdeaProjects/portfolio-log/docs/kibana-dashboard-setup.md)
