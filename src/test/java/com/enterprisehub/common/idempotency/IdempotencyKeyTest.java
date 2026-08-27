package com.enterprisehub.common.idempotency;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.enterprisehub.common.exception.BusinessException;
import org.junit.jupiter.api.Test;

class IdempotencyKeyTest {

    @Test
    void scopesTheKeyToUserMethodAndPath() {
        String first = IdempotencyKey.redisKey(7L, "post", "/api/v1/applications/1/submit", "request-123");
        String same = IdempotencyKey.redisKey(7L, "POST", "/api/v1/applications/1/submit", "request-123");
        String otherUser = IdempotencyKey.redisKey(8L, "POST", "/api/v1/applications/1/submit", "request-123");

        assertThat(first).isEqualTo(same);
        assertThat(otherUser).isNotEqualTo(first);
        assertThat(first).startsWith("eh:idempotent:7:POST:");
    }

    @Test
    void rejectsUnsafeKeys() {
        assertThatThrownBy(() -> IdempotencyKey.redisKey(7L, "POST", "/api/v1/applications", "bad key"))
                .isInstanceOf(BusinessException.class);
    }
}
