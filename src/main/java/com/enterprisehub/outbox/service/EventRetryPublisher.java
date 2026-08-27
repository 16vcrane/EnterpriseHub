package com.enterprisehub.outbox.service;

import com.enterprisehub.config.RabbitMqConfig;
import com.enterprisehub.outbox.domain.EventEnvelope;
import com.enterprisehub.outbox.domain.OutboxEventType;
import com.rabbitmq.client.Channel;
import java.io.IOException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!local")
public class EventRetryPublisher {

    private final RabbitTemplate rabbitTemplate;

    public EventRetryPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void sendToRetry(EventEnvelope envelope, Message message) {
        String routingKey = OutboxEventType.valueOf(envelope.eventType()).routingKey();
        rabbitTemplate.send(RabbitMqConfig.RETRY_EXCHANGE, routingKey, message);
    }
}
