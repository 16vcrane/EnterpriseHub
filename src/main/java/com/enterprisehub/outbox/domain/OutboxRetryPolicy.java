package com.enterprisehub.outbox.domain;

import java.time.Duration;

public final class OutboxRetryPolicy {

    public static final int MAX_RETRIES = 10;

    private OutboxRetryPolicy() {
    }

    public static Duration delayForRetry(int retryCount) {
        if (retryCount <= 1) {
            return Duration.ofMinutes(1);
        }
        if (retryCount == 2) {
            return Duration.ofMinutes(5);
        }
        if (retryCount == 3) {
            return Duration.ofMinutes(15);
        }
        return Duration.ofMinutes(60);
    }
}
