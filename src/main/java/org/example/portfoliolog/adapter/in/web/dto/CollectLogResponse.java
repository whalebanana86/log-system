package org.example.portfoliolog.adapter.in.web.dto;

import java.time.Instant;

public record CollectLogResponse(
    String eventId,
    Instant collectedAt,
    String status
) {
}
