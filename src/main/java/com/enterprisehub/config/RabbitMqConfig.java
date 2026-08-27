package com.enterprisehub.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("!local & !test")
public class RabbitMqConfig {

    public static final String BUSINESS_EXCHANGE = "eh.business.topic";
    public static final String DEAD_LETTER_EXCHANGE = "eh.business.dlx";
    public static final String RETRY_EXCHANGE = "eh.business.retry";
    public static final String NOTIFICATION_QUEUE = "eh.notification.queue";
    public static final String AUDIT_QUEUE = "eh.audit.queue";
    public static final String STATISTICS_QUEUE = "eh.statistics.queue";
    public static final String AI_INDEX_QUEUE = "eh.ai-index.queue";

    @Bean
    TopicExchange businessExchange() {
        return new TopicExchange(BUSINESS_EXCHANGE, true, false);
    }

    @Bean
    TopicExchange retryExchange() {
        return new TopicExchange(RETRY_EXCHANGE, true, false);
    }

    @Bean
    DirectExchange deadLetterExchange() {
        return new DirectExchange(DEAD_LETTER_EXCHANGE, true, false);
    }

    @Bean
    Queue notificationQueue() {
        return durableConsumerQueue(NOTIFICATION_QUEUE);
    }

    @Bean
    Queue auditQueue() {
        return durableConsumerQueue(AUDIT_QUEUE);
    }

    @Bean
    Queue statisticsQueue() {
        return durableConsumerQueue(STATISTICS_QUEUE);
    }

    @Bean
    Queue aiIndexQueue() {
        return durableConsumerQueue(AI_INDEX_QUEUE);
    }

    @Bean
    Binding notificationBinding(Queue notificationQueue, TopicExchange businessExchange) {
        return BindingBuilder.bind(notificationQueue)
                .to(businessExchange)
                .with("enterprise.#");
    }

    @Bean
    Binding auditBinding(Queue auditQueue, TopicExchange businessExchange) {
        return BindingBuilder.bind(auditQueue).to(businessExchange).with("enterprise.#");
    }

    @Bean
    Binding statisticsBinding(Queue statisticsQueue, TopicExchange businessExchange) {
        return BindingBuilder.bind(statisticsQueue).to(businessExchange).with("enterprise.#");
    }

    @Bean
    Binding aiIndexBinding(Queue aiIndexQueue, TopicExchange businessExchange) {
        return BindingBuilder.bind(aiIndexQueue).to(businessExchange).with("enterprise.file.uploaded");
    }

    @Bean
    Queue notificationRetryQueue() {
        return retryQueue(NOTIFICATION_QUEUE);
    }

    @Bean
    Queue auditRetryQueue() {
        return retryQueue(AUDIT_QUEUE);
    }

    @Bean
    Queue statisticsRetryQueue() {
        return retryQueue(STATISTICS_QUEUE);
    }

    @Bean
    Queue aiIndexRetryQueue() {
        return retryQueue(AI_INDEX_QUEUE);
    }

    @Bean
    Binding notificationRetryBinding(Queue notificationRetryQueue, TopicExchange retryExchange) {
        return BindingBuilder.bind(notificationRetryQueue).to(retryExchange).with("enterprise.#");
    }

    @Bean
    Binding auditRetryBinding(Queue auditRetryQueue, TopicExchange retryExchange) {
        return BindingBuilder.bind(auditRetryQueue).to(retryExchange).with("enterprise.#");
    }

    @Bean
    Binding statisticsRetryBinding(Queue statisticsRetryQueue, TopicExchange retryExchange) {
        return BindingBuilder.bind(statisticsRetryQueue).to(retryExchange).with("enterprise.#");
    }

    @Bean
    Binding aiIndexRetryBinding(Queue aiIndexRetryQueue, TopicExchange retryExchange) {
        return BindingBuilder.bind(aiIndexRetryQueue).to(retryExchange).with("enterprise.file.uploaded");
    }

    @Bean
    Queue notificationDeadLetterQueue() {
        return deadLetterQueue(NOTIFICATION_QUEUE);
    }

    @Bean
    Queue auditDeadLetterQueue() {
        return deadLetterQueue(AUDIT_QUEUE);
    }

    @Bean
    Queue statisticsDeadLetterQueue() {
        return deadLetterQueue(STATISTICS_QUEUE);
    }

    @Bean
    Queue aiIndexDeadLetterQueue() {
        return deadLetterQueue(AI_INDEX_QUEUE);
    }

    @Bean
    Binding notificationDeadLetterBinding(Queue notificationDeadLetterQueue, DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(notificationDeadLetterQueue).to(deadLetterExchange).with(deadLetterKey(NOTIFICATION_QUEUE));
    }

    @Bean
    Binding auditDeadLetterBinding(Queue auditDeadLetterQueue, DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(auditDeadLetterQueue).to(deadLetterExchange).with(deadLetterKey(AUDIT_QUEUE));
    }

    @Bean
    Binding statisticsDeadLetterBinding(Queue statisticsDeadLetterQueue, DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(statisticsDeadLetterQueue).to(deadLetterExchange).with(deadLetterKey(STATISTICS_QUEUE));
    }

    @Bean
    Binding aiIndexDeadLetterBinding(Queue aiIndexDeadLetterQueue, DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(aiIndexDeadLetterQueue).to(deadLetterExchange).with(deadLetterKey(AI_INDEX_QUEUE));
    }

    private Queue durableConsumerQueue(String queueName) {
        return QueueBuilder.durable(queueName)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(deadLetterKey(queueName))
                .build();
    }

    private Queue retryQueue(String queueName) {
        return QueueBuilder.durable(queueName + ".retry")
                .ttl(60_000)
                .deadLetterExchange(BUSINESS_EXCHANGE)
                .build();
    }

    private Queue deadLetterQueue(String queueName) {
        return QueueBuilder.durable(deadLetterKey(queueName)).build();
    }

    private String deadLetterKey(String queueName) {
        return queueName + ".dlq";
    }
}
