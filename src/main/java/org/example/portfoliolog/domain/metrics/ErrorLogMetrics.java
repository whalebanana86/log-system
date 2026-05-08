package org.example.portfoliolog.domain.metrics;

import java.time.Instant;

public record ErrorLogMetrics(
    String service,
    String errorMessage,
    Instant windowStart,
    Instant windowEnd,
    long errorCount
) {
}
