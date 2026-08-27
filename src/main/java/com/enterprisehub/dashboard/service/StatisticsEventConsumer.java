package com.enterprisehub.dashboard.service;

import com.enterprisehub.config.RabbitMqConfig;
import com.enterprisehub.outbox.domain.EventEnvelope;
import com.enterprisehub.outbox.service.EventIdempotencyService;
import com.enterprisehub.outbox.service.EventRetryPublisher;
import com.enterprisehub.outbox.service.ManualAckEventConsumerSupport;
import com.enterprisehub.observability.OperationalMetrics;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import java.io.IOException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!local")
public class StatisticsEventConsumer extends ManualAckEventConsumerSupport {

    private final DashboardApplicationService dashboardService;

    public StatisticsEventConsumer(
            EventIdempotencyService eventIdempotencyService,
            EventRetryPublisher eventRetryPublisher,
            ObjectMapper objectMapper,
            DashboardApplicationService dashboardService,
            OperationalMetrics operationalMetrics
    ) {
        super(eventIdempotencyService, eventRetryPublisher, objectMapper, operationalMetrics);
        this.dashboardService = dashboardService;
    }

    @RabbitListener(queues = RabbitMqConfig.STATISTICS_QUEUE)
    public void onMessage(Message message, Channel channel) throws IOException {
        consume("statistics", message, channel);
    }

    @Override
    protected void handle(EventEnvelope event) {
        dashboardService.evictCaches();
    }
}
