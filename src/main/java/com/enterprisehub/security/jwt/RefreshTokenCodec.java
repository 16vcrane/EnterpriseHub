package com.enterprisehub.security.jwt;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

public final class RefreshTokenCodec {

    private RefreshTokenCodec() {
    }

    public static String issue(String sessionId) {
        return sessionId + "." + UUID.randomUUID().toString().replace("-", "");
    }

    public static String sessionId(String refreshToken) {
        int index = refreshToken.indexOf('.');
        if (index <= 0) {
            return null;
        }
        return refreshToken.substring(0, index);
    }

    public static String rawToken(String refreshToken) {
        int index = refreshToken.indexOf('.');
        if (index < 0 || index + 1 >= refreshToken.length()) {
            return null;
        }
        return refreshToken.substring(index + 1);
    }

    public static String hash(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(rawToken.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("sha-256 not available", exception);
        }
    }
}
