package com.enterprisehub.audit.vo;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDateTime;

public record AuditLogVo(
        Long id,
        String traceId,
        String eventId,
        Long userId,
        String username,
        String operation,
        String module,
        String resourceType,
        String resourceId,
        String requestMethod,
        String requestUri,
        String requestIp,
        String result,
        String errorCode,
        JsonNode detail,
        LocalDateTime createdAt
) {
}
