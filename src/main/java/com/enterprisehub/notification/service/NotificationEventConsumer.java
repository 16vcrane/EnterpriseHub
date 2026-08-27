package com.enterprisehub.notification.service;

import com.enterprisehub.application.entity.BusinessApplicationEntity;
import com.enterprisehub.application.mapper.BusinessApplicationMapper;
import com.enterprisehub.config.RabbitMqConfig;
import com.enterprisehub.outbox.domain.EventEnvelope;
import com.enterprisehub.outbox.service.EventIdempotencyService;
import com.enterprisehub.outbox.service.EventRetryPublisher;
import com.enterprisehub.outbox.service.ManualAckEventConsumerSupport;
import com.enterprisehub.observability.OperationalMetrics;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!local")
public class NotificationEventConsumer extends ManualAckEventConsumerSupport {

    private final NotificationApplicationService notificationService;
    private final BusinessApplicationMapper applicationMapper;

    public NotificationEventConsumer(
            EventIdempotencyService eventIdempotencyService,
            EventRetryPublisher eventRetryPublisher,
            ObjectMapper objectMapper,
            NotificationApplicationService notificationService,
            BusinessApplicationMapper applicationMapper,
            OperationalMetrics operationalMetrics
    ) {
        super(eventIdempotencyService, eventRetryPublisher, objectMapper, operationalMetrics);
        this.notificationService = notificationService;
        this.applicationMapper = applicationMapper;
    }

    @RabbitListener(queues = RabbitMqConfig.NOTIFICATION_QUEUE)
    public void onMessage(Message message, Channel channel) throws java.io.IOException {
        consume("notification", message, channel);
    }

    @Override
    protected void handle(EventEnvelope event) {
        JsonNode payload = event.payload();
        Long recipientId = recipient(event, payload);
        if (recipientId == null) {
            return;
        }
        notificationService.create(
                recipientId,
                title(event.eventType()),
                content(event, payload),
                event.aggregateType(),
                event.aggregateId()
        );
    }

    private Long recipient(EventEnvelope event, JsonNode payload) {
        Long recipient = switch (event.eventType()) {
            case "APPLICATION_SUBMITTED" -> payload.path("applicantId").asLong();
            case "CONTRACT_EXPIRING" -> payload.path("ownerId").asLong();
            case "ASSET_ASSIGNED" -> payload.path("toUserId").asLong();
            case "ASSET_RETURNED", "EXPENSE_REIMBURSED" -> payload.path("userId").asLong();
            case "APPLICATION_APPROVED", "APPLICATION_REJECTED", "APPLICATION_COMPLETED" -> applicantId(event.aggregateId());
            default -> null;
        };
        return recipient == null || recipient <= 0 ? null : recipient;
    }

    private Long applicantId(Long applicationId) {
        BusinessApplicationEntity application = applicationMapper.selectById(applicationId);
        return application == null ? null : application.getApplicantId();
    }

    private String title(String eventType) {
        return switch (eventType) {
            case "APPLICATION_SUBMITTED" -> "Application submitted";
            case "APPLICATION_APPROVED" -> "Application approved";
            case "APPLICATION_REJECTED" -> "Application rejected";
            case "APPLICATION_COMPLETED" -> "Application completed";
            case "CONTRACT_EXPIRING" -> "Contract expiry reminder";
            case "ASSET_ASSIGNED" -> "Asset assigned";
            case "ASSET_RETURNED" -> "Asset returned";
            case "EXPENSE_REIMBURSED" -> "Expense reimbursed";
            default -> "Business notification";
        };
    }

    private String content(EventEnvelope event, JsonNode payload) {
        String number = payload.path("applicationNo").asText(
                payload.path("contractNo").asText(payload.path("assetNo").asText(payload.path("expenseNo").asText("")))
        );
        return number.isBlank()
                ? event.eventType()
                : event.eventType() + ": " + number;
    }
}
