# Kibana 대시보드 명세

## 대시보드 이름

`실시간 로그 운영 대시보드`

## 패널 1: 서비스별 에러율 추이

- 데이터 뷰: `Service Log Aggregates`
- 타입: Line
- X축: `windowStart`
- Y축: `Average of errorRate`
- Breakdown: `service`
- 필터: 최근 15분

## 패널 2: 서비스별 로그 수

- 데이터 뷰: `Service Log Aggregates`
- 타입: Bar
- X축: `windowStart`
- Y축: `Sum of totalCount`
- Breakdown: `service`
- 필터: 최근 15분

## 패널 3: 서비스별 평균 응답시간

- 데이터 뷰: `Service Log Aggregates`
- 타입: Line
- X축: `windowStart`
- Y축: `Average of avgDurationMs`
- Breakdown: `service`
- 필터: 최근 15분

## 패널 4: 느린 API 찾기

- 데이터 뷰: `Service Logs`
- 타입: Horizontal bar
- Y축: `Top values of path`
- X축: `Average of durationMs`
- Breakdown: `service`
- 필터: `durationMs >= 1000`

## 패널 5: Top N 에러 메시지

- 데이터 뷰: `Service Error Aggregates`
- 타입: Horizontal bar
- Y축: `Top values of errorMessage`
- X축: `Sum of errorCount`
- 필터: 최근 15분
- 정렬: `errorCount` 내림차순

## 패널 6: 최근 원시 ERROR 로그

- 데이터 뷰: `Service Logs`
- 타입: Table
- 컬럼:
  - `timestamp`
  - `service`
  - `method`
  - `level`
  - `message`
  - `durationMs`
  - `host`
  - `traceId`
- 필터: `level : "ERROR"`
