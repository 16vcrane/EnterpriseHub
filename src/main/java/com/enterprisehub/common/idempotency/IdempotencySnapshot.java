package com.enterprisehub.common.idempotency;

public record IdempotencySnapshot(
        boolean processing,
        int status,
        String contentType,
        String body
) {

    public static IdempotencySnapshot inProgress() {
        return new IdempotencySnapshot(true, 0, null, null);
    }
}
