package com.enterprisehub.outbox.service;

import com.enterprisehub.outbox.domain.EventEnvelope;
import com.enterprisehub.observability.OperationalMetrics;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.amqp.core.Message;

/**
 * Shared listener support for the notification, audit, statistics and AI-index consumers.
 * Concrete consumers are added with their owning modules so an event is never acknowledged
 * before its business result can be recorded.
 */
public abstract class ManualAckEventConsumerSupport {

    private final EventIdempotencyService eventIdempotencyService;
    private final EventRetryPublisher eventRetryPublisher;
    private final ObjectMapper objectMapper;
    private final OperationalMetrics operationalMetrics;

    protected ManualAckEventConsumerSupport(
            EventIdempotencyService eventIdempotencyService,
            EventRetryPublisher eventRetryPublisher,
            ObjectMapper objectMapper
    ) {
        this(eventIdempotencyService, eventRetryPublisher, objectMapper, null);
    }

    protected ManualAckEventConsumerSupport(
            EventIdempotencyService eventIdempotencyService,
            EventRetryPublisher eventRetryPublisher,
            ObjectMapper objectMapper,
            OperationalMetrics operationalMetrics
    ) {
        this.eventIdempotencyService = eventIdempotencyService;
        this.eventRetryPublisher = eventRetryPublisher;
        this.objectMapper = objectMapper;
        this.operationalMetrics = operationalMetrics;
    }

    protected void consume(String consumerName, Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        try {
            EventEnvelope envelope = objectMapper.readValue(
                    new String(message.getBody(), StandardCharsets.UTF_8),
                    EventEnvelope.class
            );
            boolean alreadyProcessed = eventIdempotencyService.isProcessed(consumerName, envelope.eventId());
            if (!alreadyProcessed) {
                handle(envelope);
                eventIdempotencyService.markProcessed(consumerName, envelope.eventId());
            }
            channel.basicAck(deliveryTag, false);
            recordMetric(consumerName, alreadyProcessed ? "duplicate" : "success");
        } catch (RetryableEventException exception) {
            EventEnvelope envelope = objectMapper.readValue(
                    new String(message.getBody(), StandardCharsets.UTF_8),
                    EventEnvelope.class
            );
            eventRetryPublisher.sendToRetry(envelope, message);
            channel.basicAck(deliveryTag, false);
            recordMetric(consumerName, "retry");
        } catch (Exception exception) {
            channel.basicReject(deliveryTag, false);
            recordMetric(consumerName, "failure");
        }
    }

    private void recordMetric(String consumerName, String outcome) {
        if (operationalMetrics != null) {
            operationalMetrics.messageConsumed(consumerName, outcome);
        }
    }

    protected abstract void handle(EventEnvelope envelope);

    public static class RetryableEventException extends RuntimeException {

        public RetryableEventException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
