package org.example.portfoliolog.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import org.example.portfoliolog.application.port.in.CollectLogCommand;
import org.example.portfoliolog.application.port.in.CollectLogResult;
import org.example.portfoliolog.application.port.out.LogEventPublisher;
import org.example.portfoliolog.domain.log.LogEvent;
import org.example.portfoliolog.domain.log.LogLevel;
import org.junit.jupiter.api.Test;

class CollectLogServiceTest {

  @Test
  void collectShouldPublishLogEvent() {
    RecordingPublisher publisher = new RecordingPublisher();
    Clock clock = Clock.fixed(Instant.parse("2026-04-16T00:00:00Z"), ZoneOffset.UTC);
    CollectLogService service = new CollectLogService(publisher, clock);

    CollectLogCommand command = new CollectLogCommand(
        Instant.parse("2026-04-16T00:00:01Z"),
        "payment-api",
        "POST",
        "1.0.0",
        LogLevel.ERROR,
        "Payment timeout",
        "trace-1",
        "span-1",
        "payment-host-1",
        "prod",
        500,
        2450L,
        "/payments/approve",
        Map.of("region", "ap-northeast-2")
    );

    CollectLogResult result = service.collect(command);

    assertThat(result.eventId()).isNotBlank();
    assertThat(result.collectedAt()).isEqualTo(Instant.parse("2026-04-16T00:00:00Z"));
    assertThat(publisher.publishedEvent).isNotNull();
    assertThat(publisher.publishedEvent.message()).isEqualTo("Payment timeout");
    assertThat(publisher.publishedEvent.service()).isEqualTo("payment-api");
    assertThat(publisher.publishedEvent.method()).isEqualTo("POST");
    assertThat(publisher.publishedEvent.version()).isEqualTo("1.0.0");
    assertThat(publisher.publishedEvent.durationMs()).isEqualTo(2450L);
  }

  private static final class RecordingPublisher implements LogEventPublisher {
    private LogEvent publishedEvent;

    @Override
    public void publish(LogEvent logEvent) {
      this.publishedEvent = logEvent;
    }
  }
}
