package org.example.portfoliolog.domain.log;

import java.time.Instant;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;

public record LogEvent(
    String eventId,
    Instant timestamp,
    String service,
    String method,
    String version,
    LogLevel level,
    String message,
    String traceId,
    String spanId,
    String host,
    String environment,
    Integer statusCode,
    Long durationMs,
    String path,
    Map<String, String> metadata,
    Instant collectedAt
) {

  public LogEvent {
    Objects.requireNonNull(eventId, "eventId must not be null");
    Objects.requireNonNull(timestamp, "timestamp must not be null");
    Objects.requireNonNull(service, "service must not be null");
    Objects.requireNonNull(level, "level must not be null");
    Objects.requireNonNull(message, "message must not be null");
    Objects.requireNonNull(host, "host must not be null");
    Objects.requireNonNull(environment, "environment must not be null");
    Objects.requireNonNull(collectedAt, "collectedAt must not be null");
    metadata = metadata == null ? Collections.emptyMap() : Collections.unmodifiableMap(metadata);
  }
}
