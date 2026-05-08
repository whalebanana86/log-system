package org.example.portfoliolog.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.example.portfoliolog.application.port.out.ServiceLogMetricsStore;
import org.example.portfoliolog.domain.metrics.ServiceLogMetrics;
import org.junit.jupiter.api.Test;

class StoreServiceLogMetricsServiceTest {

  @Test
  void storeShouldDelegateToMetricsStore() {
    RecordingStore store = new RecordingStore();
    StoreServiceLogMetricsService service = new StoreServiceLogMetricsService(store);

    ServiceLogMetrics metrics = new ServiceLogMetrics(
        "payment-api",
        Instant.parse("2026-04-16T10:15:00Z"),
        Instant.parse("2026-04-16T10:16:00Z"),
        100,
        12,
        0.12d,
        420.5d,
        2400L,
        8L
    );

    service.store(metrics);

    assertThat(store.savedMetrics).isEqualTo(metrics);
  }

  private static final class RecordingStore implements ServiceLogMetricsStore {
    private ServiceLogMetrics savedMetrics;

    @Override
    public void save(ServiceLogMetrics metrics) {
      this.savedMetrics = metrics;
    }
  }
}
