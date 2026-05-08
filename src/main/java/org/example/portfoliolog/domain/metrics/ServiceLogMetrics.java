package org.example.portfoliolog.domain.metrics;

import java.time.Instant;

public record ServiceLogMetrics(
    String service,
    Instant windowStart,
    Instant windowEnd,
    long totalCount,
    long errorCount,
    double errorRate,
    double avgDurationMs,
    long maxDurationMs,
    long slowRequestCount
) {
}
