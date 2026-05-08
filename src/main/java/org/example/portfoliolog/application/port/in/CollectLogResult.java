package org.example.portfoliolog.application.port.in;

import java.time.Instant;

public record CollectLogResult(
    String eventId,
    Instant collectedAt
) {
}
