package com.enterprisehub.security.jwt;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "enterprise.security")
public record EnterpriseJwtProperties(
        Duration accessTokenTtl,
        Duration refreshTokenTtl,
        String jwtSecret
) {
}
