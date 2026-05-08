package org.example.portfoliolog.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Map;
import org.example.portfoliolog.application.port.out.LogEventStore;
import org.example.portfoliolog.domain.log.LogEvent;
import org.example.portfoliolog.domain.log.LogLevel;
import org.junit.jupiter.api.Test;

class StoreLogEventServiceTest {

  @Test
  void storeShouldDelegateToLogEventStore() {
    RecordingStore store = new RecordingStore();
    StoreLogEventService service = new StoreLogEventService(store);

    LogEvent logEvent = new LogEvent(
        "event-1",
        Instant.parse("2026-04-16T00:00:01Z"),
        "order-api",
        "POST",
        "1.0.0",
        LogLevel.INFO,
        "Order created",
        "trace-1",
        "span-1",
        "order-host-1",
        "prod",
        201,
        320L,
        "/orders",
        Map.of("region", "ap-northeast-2"),
        Instant.parse("2026-04-16T00:00:02Z")
    );

    service.store(logEvent);

    assertThat(store.savedEvent).isEqualTo(logEvent);
  }

  private static final class RecordingStore implements LogEventStore {
    private LogEvent savedEvent;

    @Override
    public void save(LogEvent logEvent) {
      this.savedEvent = logEvent;
    }
  }
}
