package com.enterprisehub.outbox.domain;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;

public record EventEnvelope(
        String eventId,
        String eventType,
        Instant occurredAt,
        String producer,
        String traceId,
        String aggregateType,
        Long aggregateId,
        int schemaVersion,
        JsonNode payload
) {
}
