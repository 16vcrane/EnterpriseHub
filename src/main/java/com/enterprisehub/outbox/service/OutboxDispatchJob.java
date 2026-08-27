package com.enterprisehub.outbox.service;

import com.enterprisehub.config.RabbitMqConfig;
import com.enterprisehub.outbox.domain.OutboxEventType;
import com.enterprisehub.outbox.domain.OutboxRetryPolicy;
import com.enterprisehub.outbox.entity.OutboxEventEntity;
import com.enterprisehub.outbox.mapper.OutboxEventMapper;
import com.enterprisehub.observability.OperationalMetrics;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Profile("!local")
public class OutboxDispatchJob {

    private static final Logger log = LoggerFactory.getLogger(OutboxDispatchJob.class);

    private final OutboxEventMapper outboxEventMapper;
    private final OutboxEventService outboxEventService;
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;
    private final int batchSize;
    private final Duration confirmTimeout;
    private final OperationalMetrics operationalMetrics;

    public OutboxDispatchJob(
            OutboxEventMapper outboxEventMapper,
            OutboxEventService outboxEventService,
            RabbitTemplate rabbitTemplate,
            ObjectMapper objectMapper,
            @org.springframework.beans.factory.annotation.Value("${enterprise.outbox.batch-size:100}") int batchSize,
            @org.springframework.beans.factory.annotation.Value("${enterprise.outbox.confirm-timeout:PT5S}") Duration confirmTimeout,
            OperationalMetrics operationalMetrics
    ) {
        this.outboxEventMapper = outboxEventMapper;
        this.outboxEventService = outboxEventService;
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
        this.batchSize = batchSize;
        this.confirmTimeout = confirmTimeout;
        this.operationalMetrics = operationalMetrics;
    }

    @Scheduled(fixedDelayString = "${enterprise.outbox.dispatch-interval:PT5S}")
    @SchedulerLock(name = "outboxDispatchJob", lockAtMostFor = "PT4S")
    public void dispatch() {
        operationalMetrics.recordJob("outbox_dispatch", this::dispatchEvents);
    }

    private void dispatchEvents() {
        List<OutboxEventEntity> events = outboxEventMapper.selectDispatchable(batchSize);
        for (OutboxEventEntity event : events) {
            publish(event);
        }
    }

    void publish(OutboxEventEntity event) {
        try {
            String routingKey = OutboxEventType.valueOf(event.getEventType()).routingKey();
            String body = objectMapper.writeValueAsString(outboxEventService.envelope(event));
            rabbitTemplate.invoke(operations -> {
                operations.convertAndSend(
                        RabbitMqConfig.BUSINESS_EXCHANGE,
                        routingKey,
                        body,
                        message -> configureMessage(message, event)
                );
                operations.waitForConfirmsOrDie(confirmTimeout.toMillis());
                return null;
            });
            outboxEventMapper.markPublished(event.getId(), LocalDateTime.now(ZoneOffset.UTC));
        } catch (Exception exception) {
            markFailure(event, exception);
        }
    }

    private org.springframework.amqp.core.Message configureMessage(
            org.springframework.amqp.core.Message message,
            OutboxEventEntity event
    ) {
        MessageProperties properties = message.getMessageProperties();
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        properties.setContentEncoding("UTF-8");
        properties.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
        properties.setMessageId(event.getEventId());
        properties.setHeader("eventType", event.getEventType());
        return message;
    }

    private void markFailure(OutboxEventEntity event, Exception exception) {
        int retryCount = event.getRetryCount() + 1;
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        LocalDateTime nextRetryAt = retryCount >= OutboxRetryPolicy.MAX_RETRIES
                ? null
                : now.plus(OutboxRetryPolicy.delayForRetry(retryCount));
        outboxEventMapper.markFailed(
                event.getId(),
                retryCount,
                nextRetryAt,
                abbreviatedMessage(exception),
                now
        );
        log.warn(
                "Outbox event publish failed, eventId={}, eventType={}, retryCount={}",
                event.getEventId(),
                event.getEventType(),
                retryCount
        );
    }

    private String abbreviatedMessage(Exception exception) {
        String message = exception.getClass().getSimpleName() + ": " + exception.getMessage();
        return message.length() <= 1000 ? message : message.substring(0, 1000);
    }
}
