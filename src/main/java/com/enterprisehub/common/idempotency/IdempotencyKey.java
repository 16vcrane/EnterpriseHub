package com.enterprisehub.common.idempotency;

import com.enterprisehub.common.exception.BusinessException;
import com.enterprisehub.common.exception.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public final class IdempotencyKey {

    private static final String PREFIX = "eh:idempotent:";
    private static final String KEY_PATTERN = "[A-Za-z0-9._:-]{1,128}";

    private IdempotencyKey() {
    }

    public static String redisKey(Long userId, String method, String path, String idempotencyKey) {
        if (idempotencyKey == null || !idempotencyKey.matches(KEY_PATTERN)) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Idempotency-Key has an invalid format");
        }
        return PREFIX + userId + ":" + method.toUpperCase() + ":" + pathHash(path) + ":" + idempotencyKey;
    }

    public static String pathHash(String path) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(path.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(24);
            for (int index = 0; index < 12; index++) {
                result.append(String.format("%02x", hash[index]));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
