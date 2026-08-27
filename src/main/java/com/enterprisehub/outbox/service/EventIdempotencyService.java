package com.enterprisehub.outbox.service;

import java.time.Duration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
@Profile("!local")
public class EventIdempotencyService {

    private static final Duration TTL = Duration.ofHours(24);

    private final StringRedisTemplate redisTemplate;

    public EventIdempotencyService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public boolean isProcessed(String consumerName, String eventId) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key(consumerName, eventId)));
    }

    public void markProcessed(String consumerName, String eventId) {
        redisTemplate.opsForValue().set(key(consumerName, eventId), "1", TTL);
    }

    private String key(String consumerName, String eventId) {
        return "eh:event:dedupe:" + consumerName + ":" + eventId;
    }
}
