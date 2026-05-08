package org.example.portfoliolog.domain.metrics;

import org.example.portfoliolog.adapter.out.kafka.KafkaLogEventPayload;
import org.example.portfoliolog.domain.log.LogLevel;

/**
 * Kafka Streams 윈도우 집계에서 사용하는 누적 상태다.
 * totalDurationMs를 보관하는 이유는 평균을 계산할 때 원본 이벤트를 다시 읽지 않기 위해서다.
 */
public record ServiceLogMetricsAggregate(
    long totalCount,
    long errorCount,
    long totalDurationMs,
    long maxDurationMs,
    long slowRequestCount
) {

  private static final long SLOW_REQUEST_THRESHOLD_MS = 1000L;

  public static ServiceLogMetricsAggregate empty() {
    return new ServiceLogMetricsAggregate(0, 0, 0, 0, 0);
  }

  public ServiceLogMetricsAggregate accumulate(KafkaLogEventPayload payload) {
    long nextTotalCount = totalCount + 1;
    long nextErrorCount = payload.level() == LogLevel.ERROR ? errorCount + 1 : errorCount;
    // duration이 없는 로그도 집계는 유지하되, 0으로 처리해서 전체 처리량과 에러율 계산은 계속 가능하게 둔다.
    long duration = payload.durationMs() == null ? 0L : payload.durationMs();
    long nextTotalDurationMs = totalDurationMs + duration;
    long nextMaxDurationMs = Math.max(maxDurationMs, duration);
    long nextSlowRequestCount = duration >= SLOW_REQUEST_THRESHOLD_MS ? slowRequestCount + 1 : slowRequestCount;
    return new ServiceLogMetricsAggregate(
        nextTotalCount,
        nextErrorCount,
        nextTotalDurationMs,
        nextMaxDurationMs,
        nextSlowRequestCount
    );
  }

  public double errorRate() {
    if (totalCount == 0) {
      return 0.0d;
    }
    return (double) errorCount / totalCount;
  }

  public double avgDurationMs() {
    if (totalCount == 0) {
      return 0.0d;
    }
    return (double) totalDurationMs / totalCount;
  }
}
