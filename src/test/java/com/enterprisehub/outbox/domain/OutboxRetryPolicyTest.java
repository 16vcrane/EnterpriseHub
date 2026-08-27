package com.enterprisehub.outbox.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class OutboxRetryPolicyTest {

    @Test
    void usesTheSpecifiedBackoffSchedule() {
        assertThat(OutboxRetryPolicy.delayForRetry(1)).isEqualTo(Duration.ofMinutes(1));
        assertThat(OutboxRetryPolicy.delayForRetry(2)).isEqualTo(Duration.ofMinutes(5));
        assertThat(OutboxRetryPolicy.delayForRetry(3)).isEqualTo(Duration.ofMinutes(15));
        assertThat(OutboxRetryPolicy.delayForRetry(4)).isEqualTo(Duration.ofMinutes(60));
        assertThat(OutboxRetryPolicy.delayForRetry(10)).isEqualTo(Duration.ofMinutes(60));
    }
}
