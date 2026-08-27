package com.enterprisehub.ai.service;

import com.enterprisehub.ai.config.AiProperties;
import com.enterprisehub.common.exception.BusinessException;
import com.enterprisehub.common.exception.ErrorCode;
import java.time.Duration;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
@Profile("!local")
public class AiRateLimiter {

    private static final DateTimeFormatter MINUTE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmm");

    private final StringRedisTemplate redisTemplate;
    private final AiProperties properties;

    public AiRateLimiter(StringRedisTemplate redisTemplate, AiProperties properties) {
        this.redisTemplate = redisTemplate;
        this.properties = properties;
    }

    public void check(Long userId) {
        String key = "eh:rate:ai:" + userId + ":" + MINUTE_FORMAT.format(java.time.LocalDateTime.now(ZoneOffset.UTC));
        try {
            Long count = redisTemplate.opsForValue().increment(key);
            if (count != null && count == 1L) {
                redisTemplate.expire(key, Duration.ofMinutes(2));
            }
            if (count != null && count > properties.getRateLimitPerMinute()) {
                throw new BusinessException(ErrorCode.RATE_LIMITED, "AI request rate limit exceeded");
            }
        } catch (BusinessException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            // AI remains usable if Redis is temporarily unavailable.
        }
    }
}
