package com.enterprisehub.outbox.service;

import com.enterprisehub.common.web.TraceId;
import com.enterprisehub.outbox.domain.EventEnvelope;
import com.enterprisehub.outbox.domain.OutboxEventStatus;
import com.enterprisehub.outbox.domain.OutboxEventType;
import com.enterprisehub.outbox.entity.OutboxEventEntity;
import com.enterprisehub.outbox.mapper.OutboxEventMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("!local")
public class OutboxEventService {

    private static final String PRODUCER = "enterprise-api";

    private final OutboxEventMapper outboxEventMapper;
    private final ObjectMapper objectMapper;

    public OutboxEventService(OutboxEventMapper outboxEventMapper, ObjectMapper objectMapper) {
        this.outboxEventMapper = outboxEventMapper;
        this.objectMapper = objectMapper;
    }

    public void record(OutboxEventType eventType, Long aggregateId, Map<String, ?> payload) {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        OutboxEventEntity event = new OutboxEventEntity();
        event.setEventId(UUID.randomUUID().toString());
        event.setAggregateType(eventType.aggregateType());
        event.setAggregateId(aggregateId);
        event.setEventType(eventType.name());
        event.setPayloadJson(writePayload(traceId(), payload));
        event.setStatus(OutboxEventStatus.NEW);
        event.setRetryCount(0);
        event.setCreatedAt(now);
        event.setUpdatedAt(now);
        outboxEventMapper.insert(event);
    }

    public EventEnvelope envelope(OutboxEventEntity event) {
        return new EventEnvelope(
                event.getEventId(),
                event.getEventType(),
                event.getCreatedAt().toInstant(ZoneOffset.UTC),
                PRODUCER,
                readTraceId(event.getPayloadJson()),
                event.getAggregateType(),
                event.getAggregateId(),
                1,
                readPayload(event.getPayloadJson())
        );
    }

    private String writePayload(String traceId, Map<String, ?> payload) {
        try {
            var storedEvent = objectMapper.createObjectNode();
            storedEvent.put("traceId", traceId);
            storedEvent.set("payload", objectMapper.valueToTree(payload));
            return objectMapper.writeValueAsString(storedEvent);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("outbox payload cannot be serialized", exception);
        }
    }

    private JsonNode readPayload(String payloadJson) {
        try {
            JsonNode storedEvent = objectMapper.readTree(payloadJson);
            return storedEvent.has("payload") ? storedEvent.path("payload") : storedEvent;
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("outbox payload is invalid JSON", exception);
        }
    }

    private String readTraceId(String payloadJson) {
        try {
            JsonNode storedEvent = objectMapper.readTree(payloadJson);
            return storedEvent.path("traceId").asText("system");
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("outbox payload is invalid JSON", exception);
        }
    }

    private String traceId() {
        String currentTraceId = MDC.get(TraceId.MDC_KEY);
        return currentTraceId == null || currentTraceId.isBlank() ? "system" : currentTraceId;
    }
}
