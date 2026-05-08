package org.example.portfoliolog.application.port.in;

import java.time.Instant;
import java.util.Map;
import org.example.portfoliolog.domain.log.LogLevel;

public record CollectLogCommand(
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
    Map<String, String> metadata
) {
}
