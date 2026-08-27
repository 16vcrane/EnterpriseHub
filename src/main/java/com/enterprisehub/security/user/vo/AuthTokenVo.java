package com.enterprisehub.security.user.vo;

public record AuthTokenVo(
        String accessToken,
        String refreshToken,
        long expiresInSeconds,
        Long userId,
        String username,
        String realName
) {
}
