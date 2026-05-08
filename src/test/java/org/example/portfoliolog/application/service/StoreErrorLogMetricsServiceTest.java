package org.example.portfoliolog.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.example.portfoliolog.application.port.out.ErrorLogMetricsStore;
import org.example.portfoliolog.domain.metrics.ErrorLogMetrics;
import org.junit.jupiter.api.Test;

class StoreErrorLogMetricsServiceTest {

  @Test
  void storeShouldDelegateToMetricsStore() {
    RecordingStore store = new RecordingStore();
    StoreErrorLogMetricsService service = new StoreErrorLogMetricsService(store);

    ErrorLogMetrics metrics = new ErrorLogMetrics(
        "payment-api",
        "Payment timeout",
        Instant.parse("2026-04-16T10:15:00Z"),
        Instant.parse("2026-04-16T10:16:00Z"),
        12
    );

    service.store(metrics);

    assertThat(store.savedMetrics).isEqualTo(metrics);
  }

  private static final class RecordingStore implements ErrorLogMetricsStore {
    private ErrorLogMetrics savedMetrics;

    @Override
    public void save(ErrorLogMetrics metrics) {
      this.savedMetrics = metrics;
    }
  }
}
