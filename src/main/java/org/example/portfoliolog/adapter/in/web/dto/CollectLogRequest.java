package org.example.portfoliolog.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.Map;
import org.example.portfoliolog.application.port.in.CollectLogCommand;
import org.example.portfoliolog.domain.log.LogLevel;

public record CollectLogRequest(
    @NotNull Instant timestamp,
    @NotBlank String service,
    String method,
    String version,
    @NotNull LogLevel level,
    @NotBlank String message,
    String traceId,
    String spanId,
    @NotBlank String host,
    @NotBlank String environment,
    Integer statusCode,
    Long durationMs,
    String path,
    Map<String, String> metadata
) {

  public CollectLogCommand toCommand() {
    return new CollectLogCommand(
        timestamp,
        service,
        method,
        version,
        level,
        message,
        traceId,
        spanId,
        host,
        environment,
        statusCode,
        durationMs,
        path,
        metadata
    );
  }
}
