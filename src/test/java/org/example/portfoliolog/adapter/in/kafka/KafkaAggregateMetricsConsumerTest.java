package org.example.portfoliolog.adapter.in.kafka;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.json.JsonMapper;
import org.example.portfoliolog.application.port.in.StoreErrorLogMetricsUseCase;
import org.example.portfoliolog.application.port.in.StoreServiceLogMetricsUseCase;
import org.example.portfoliolog.domain.metrics.ErrorLogMetrics;
import org.example.portfoliolog.domain.metrics.ServiceLogMetrics;
import org.junit.jupiter.api.Test;

class KafkaAggregateMetricsConsumerTest {

  @Test
  void consumeServiceMetricsShouldStoreDomainMetrics() {
    RecordingServiceMetricsUseCase serviceUseCase = new RecordingServiceMetricsUseCase();
    RecordingErrorMetricsUseCase errorUseCase = new RecordingErrorMetricsUseCase();
    KafkaAggregateMetricsConsumer consumer = new KafkaAggregateMetricsConsumer(
        JsonMapper.builder().findAndAddModules().build(),
        serviceUseCase,
        errorUseCase
    );

    consumer.consumeServiceMetrics("""
        {
          "service": "payment-api",
          "windowStart": "2026-04-16T10:15:00Z",
          "windowEnd": "2026-04-16T10:16:00Z",
          "totalCount": 100,
          "errorCount": 12,
          "errorRate": 0.12,
          "avgDurationMs": 420.5,
          "maxDurationMs": 2400,
          "slowRequestCount": 8
        }
        """);

    assertThat(serviceUseCase.savedMetrics).isNotNull();
    assertThat(serviceUseCase.savedMetrics.service()).isEqualTo("payment-api");
    assertThat(serviceUseCase.savedMetrics.errorRate()).isEqualTo(0.12d);
    assertThat(serviceUseCase.savedMetrics.avgDurationMs()).isEqualTo(420.5d);
    assertThat(serviceUseCase.savedMetrics.maxDurationMs()).isEqualTo(2400L);
    assertThat(serviceUseCase.savedMetrics.slowRequestCount()).isEqualTo(8L);
  }

  @Test
  void consumeErrorMetricsShouldStoreDomainMetrics() {
    RecordingServiceMetricsUseCase serviceUseCase = new RecordingServiceMetricsUseCase();
    RecordingErrorMetricsUseCase errorUseCase = new RecordingErrorMetricsUseCase();
    KafkaAggregateMetricsConsumer consumer = new KafkaAggregateMetricsConsumer(
        JsonMapper.builder().findAndAddModules().build(),
        serviceUseCase,
        errorUseCase
    );

    consumer.consumeErrorMetrics("""
        {
          "service": "payment-api",
          "errorMessage": "Payment timeout",
          "windowStart": "2026-04-16T10:15:00Z",
          "windowEnd": "2026-04-16T10:16:00Z",
          "errorCount": 12
        }
        """);

    assertThat(errorUseCase.savedMetrics).isNotNull();
    assertThat(errorUseCase.savedMetrics.errorMessage()).isEqualTo("Payment timeout");
    assertThat(errorUseCase.savedMetrics.errorCount()).isEqualTo(12);
  }

  private static final class RecordingServiceMetricsUseCase implements StoreServiceLogMetricsUseCase {
    private ServiceLogMetrics savedMetrics;

    @Override
    public void store(ServiceLogMetrics metrics) {
      this.savedMetrics = metrics;
    }
  }

  private static final class RecordingErrorMetricsUseCase implements StoreErrorLogMetricsUseCase {
    private ErrorLogMetrics savedMetrics;

    @Override
    public void store(ErrorLogMetrics metrics) {
      this.savedMetrics = metrics;
    }
  }
}
