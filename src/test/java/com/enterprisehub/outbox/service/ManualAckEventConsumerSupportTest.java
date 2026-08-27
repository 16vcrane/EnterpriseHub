package com.enterprisehub.outbox.service;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.enterprisehub.outbox.domain.EventEnvelope;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.rabbitmq.client.Channel;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

class ManualAckEventConsumerSupportTest {

    @Test
    void processesDuplicateEventOnlyOnce() throws Exception {
        EventIdempotencyService idempotencyService = mock(EventIdempotencyService.class);
        EventRetryPublisher retryPublisher = mock(EventRetryPublisher.class);
        ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        EventEnvelope event = new EventEnvelope(
                "event-1",
                "APPLICATION_SUBMITTED",
                Instant.parse("2026-08-25T00:00:00Z"),
                "test",
                "trace-1",
                "BUSINESS_APPLICATION",
                1L,
                1,
                objectMapper.createObjectNode()
        );
        byte[] body = objectMapper.writeValueAsBytes(event);
        MessageProperties properties = new MessageProperties();
        properties.setDeliveryTag(123L);
        Message message = new Message(body, properties);
        Channel channel = mock(Channel.class);
        TestConsumer consumer = new TestConsumer(idempotencyService, retryPublisher, objectMapper);
        when(idempotencyService.isProcessed("test-consumer", "event-1")).thenReturn(false, true);

        consumer.consume("test-consumer", message, channel);
        consumer.consume("test-consumer", message, channel);

        org.assertj.core.api.Assertions.assertThat(consumer.handledCount.get()).isEqualTo(1);
        verify(idempotencyService).markProcessed("test-consumer", "event-1");
        verify(channel, times(2)).basicAck(123L, false);
    }

    private static final class TestConsumer extends ManualAckEventConsumerSupport {

        private final AtomicInteger handledCount = new AtomicInteger();

        private TestConsumer(
                EventIdempotencyService eventIdempotencyService,
                EventRetryPublisher eventRetryPublisher,
                ObjectMapper objectMapper
        ) {
            super(eventIdempotencyService, eventRetryPublisher, objectMapper);
        }

        @Override
        protected void handle(EventEnvelope envelope) {
            handledCount.incrementAndGet();
        }
    }
}
