package com.enterprisehub.audit.service;

import com.enterprisehub.config.RabbitMqConfig;
import com.enterprisehub.outbox.domain.EventEnvelope;
import com.enterprisehub.outbox.service.EventIdempotencyService;
import com.enterprisehub.outbox.service.EventRetryPublisher;
import com.enterprisehub.outbox.service.ManualAckEventConsumerSupport;
import com.enterprisehub.observability.OperationalMetrics;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@Profile("!local")
public class AuditEventConsumer extends ManualAckEventConsumerSupport {

    private final AuditLogApplicationService auditLogService;
    private final ObjectMapper objectMapper;

    public AuditEventConsumer(
            EventIdempotencyService eventIdempotencyService,
            EventRetryPublisher eventRetryPublisher,
            ObjectMapper objectMapper,
            AuditLogApplicationService auditLogService,
            OperationalMetrics operationalMetrics
    ) {
        super(eventIdempotencyService, eventRetryPublisher, objectMapper, operationalMetrics);
        this.objectMapper = objectMapper;
        this.auditLogService = auditLogService;
    }

    @RabbitListener(queues = RabbitMqConfig.AUDIT_QUEUE)
    public void onMessage(Message message, Channel channel) throws IOException {
        consume("audit", message, channel);
    }

    @Override
    protected void handle(EventEnvelope event) {
        Map<String, Object> detail = new LinkedHashMap<>(
                objectMapper.convertValue(event.payload(), new TypeReference<Map<String, Object>>() { })
        );
        detail.put("producer", event.producer());
        detail.put("occurredAt", event.occurredAt().toString());
        try {
            auditLogService.recordEvent(
                    event.eventId(),
                    event.traceId(),
                    event.eventType(),
                    event.aggregateType(),
                    event.aggregateType(),
                    String.valueOf(event.aggregateId()),
                    operatorId(detail),
                    detail
            );
        } catch (DuplicateKeyException ignored) {
            // The database unique event id is the durable idempotency boundary for audit records.
        }
    }

    private Long operatorId(Map<String, Object> detail) {
        for (String key : new String[] {"operatorId", "approverId", "applicantId", "ownerId", "userId", "toUserId"}) {
            Object value = detail.get(key);
            if (value instanceof Number number && number.longValue() > 0) {
                return number.longValue();
            }
        }
        return null;
    }
}
