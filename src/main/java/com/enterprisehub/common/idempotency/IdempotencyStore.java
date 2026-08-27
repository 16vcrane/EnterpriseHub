package com.enterprisehub.common.idempotency;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
@Profile("!local")
public class IdempotencyStore {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final Duration ttl;

    public IdempotencyStore(
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper,
            @Value("${enterprise.idempotency.ttl:PT10M}") Duration ttl
    ) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.ttl = ttl;
    }

    public IdempotencySnapshot begin(String key) {
        String serialized = serialize(IdempotencySnapshot.inProgress());
        Boolean created = redisTemplate.opsForValue().setIfAbsent(key, serialized, ttl);
        if (Boolean.TRUE.equals(created)) {
            return null;
        }
        return deserialize(redisTemplate.opsForValue().get(key));
    }

    public void complete(String key, int status, String contentType, String body) {
        redisTemplate.opsForValue().set(key, serialize(new IdempotencySnapshot(false, status, contentType, body)), ttl);
    }

    public void clear(String key) {
        redisTemplate.delete(key);
    }

    private String serialize(IdempotencySnapshot snapshot) {
        try {
            return objectMapper.writeValueAsString(snapshot);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("idempotency snapshot cannot be serialized", exception);
        }
    }

    private IdempotencySnapshot deserialize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(value, IdempotencySnapshot.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("idempotency snapshot is invalid", exception);
        }
    }
}
