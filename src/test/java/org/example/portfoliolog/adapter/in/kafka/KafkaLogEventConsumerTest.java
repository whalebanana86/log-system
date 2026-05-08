package org.example.portfoliolog.adapter.in.kafka;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.json.JsonMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.example.portfoliolog.application.port.in.StoreLogEventUseCase;
import org.example.portfoliolog.domain.log.LogEvent;
import org.example.portfoliolog.domain.log.LogLevel;
import org.junit.jupiter.api.Test;

class KafkaLogEventConsumerTest {

  @Test
  void consumeShouldConvertPayloadAndStore() throws Exception {
    RecordingUseCase useCase = new RecordingUseCase();
    var objectMapper = JsonMapper.builder().findAndAddModules().build();
    Clock clock = Clock.fixed(Instant.parse("2026-04-21T05:00:00Z"), ZoneOffset.UTC);
    KafkaLogEventConsumer consumer = new KafkaLogEventConsumer(objectMapper, clock, useCase);

    String payload = """
        {
          "eventId": "event-1",
          "timestamp": "2026-04-16T10:15:30Z",
          "service": "payment-api",
          "method": "POST",
          "version": "1.0.0",
          "level": "ERROR",
          "message": "Payment timeout",
          "traceId": "trace-1",
          "spanId": "span-1",
          "host": "payment-host-1",
          "environment": "prod",
          "statusCode": 500,
          "durationMs": 2450,
          "path": "/payments/approve",
          "metadata": {
            "region": "ap-northeast-2"
          },
          "collectedAt": "2026-04-16T10:15:31Z"
        }
        """;

    consumer.consume(payload);

    assertThat(useCase.savedLogEvent).isNotNull();
    assertThat(useCase.savedLogEvent.service()).isEqualTo("payment-api");
    assertThat(useCase.savedLogEvent.level()).isEqualTo(LogLevel.ERROR);
    assertThat(useCase.savedLogEvent.method()).isEqualTo("POST");
    assertThat(useCase.savedLogEvent.version()).isEqualTo("1.0.0");
    assertThat(useCase.savedLogEvent.durationMs()).isEqualTo(2450L);
  }

  @Test
  void consumeShouldBackfillEventIdAndCollectedAtForDirectKafkaPayload() throws Exception {
    RecordingUseCase useCase = new RecordingUseCase();
    var objectMapper = JsonMapper.builder().findAndAddModules().build();
    Clock clock = Clock.fixed(Instant.parse("2026-04-21T05:00:00Z"), ZoneOffset.UTC);
    KafkaLogEventConsumer consumer = new KafkaLogEventConsumer(objectMapper, clock, useCase);

    String payload = """
        {
          "timestamp": 1776747599.529309000,
          "service": "nailtoctoc-spring-back",
          "method": "POST",
          "version": "unknown",
          "level": "ERROR",
          "message": "Unexpected error",
          "traceId": "69e7044f363fca3b28daf718bff98c13",
          "spanId": "74467a63661364cc",
          "host": "kjwui-MacBookPro.local",
          "environment": "local",
          "statusCode": 500,
          "durationMs": 0,
          "path": "/api/admin/vending-machine",
          "metadata": {
            "exceptionClass": "org.springframework.dao.InvalidDataAccessApiUsageException",
            "clientIp": "0:0:0:0:0:0:0:1",
            "requestUri": "/api/admin/vending-machine"
          }
        }
        """;

    consumer.consume(payload);

    assertThat(useCase.savedLogEvent).isNotNull();
    assertThat(useCase.savedLogEvent.eventId()).isNotBlank();
    assertThat(useCase.savedLogEvent.collectedAt()).isEqualTo(Instant.parse("2026-04-21T05:00:00Z"));
    assertThat(useCase.savedLogEvent.service()).isEqualTo("nailtoctoc-spring-back");
    assertThat(useCase.savedLogEvent.level()).isEqualTo(LogLevel.ERROR);
  }

  private static final class RecordingUseCase implements StoreLogEventUseCase {
    private LogEvent savedLogEvent;

    @Override
    public void store(LogEvent logEvent) {
      this.savedLogEvent = logEvent;
    }
  }
}
