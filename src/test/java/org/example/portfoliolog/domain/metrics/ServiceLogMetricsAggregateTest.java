package org.example.portfoliolog.domain.metrics;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Map;
import org.example.portfoliolog.adapter.out.kafka.KafkaLogEventPayload;
import org.example.portfoliolog.domain.log.LogLevel;
import org.junit.jupiter.api.Test;

class ServiceLogMetricsAggregateTest {

  @Test
  void accumulateShouldTrackTotalCountAndErrorCount() {
    ServiceLogMetricsAggregate aggregate = ServiceLogMetricsAggregate.empty()
        .accumulate(payload(LogLevel.INFO, "Order created"))
        .accumulate(payload(LogLevel.ERROR, "Payment timeout"))
        .accumulate(payload(LogLevel.ERROR, "DB timeout"));

    assertThat(aggregate.totalCount()).isEqualTo(3);
    assertThat(aggregate.errorCount()).isEqualTo(2);
    assertThat(aggregate.errorRate()).isEqualTo(2.0d / 3.0d);
    assertThat(aggregate.avgDurationMs()).isEqualTo(700.0d);
    assertThat(aggregate.maxDurationMs()).isEqualTo(1200L);
    assertThat(aggregate.slowRequestCount()).isEqualTo(1L);
  }

  private KafkaLogEventPayload payload(LogLevel level, String message) {
    return new KafkaLogEventPayload(
        "event-1",
        Instant.parse("2026-04-16T00:00:00Z"),
        "order-api",
        "GET",
        "1.0.0",
        level,
        message,
        "trace-1",
        "span-1",
        "order-host-1",
        "prod",
        200,
        switch (message) {
          case "Order created" -> 300L;
          case "Payment timeout" -> 600L;
          default -> 1200L;
        },
        "/orders",
        Map.of("region", "ap-northeast-2"),
        Instant.parse("2026-04-16T00:00:01Z")
    );
  }
}
