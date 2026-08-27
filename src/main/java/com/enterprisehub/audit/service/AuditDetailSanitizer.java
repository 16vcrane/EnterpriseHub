package com.enterprisehub.audit.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class AuditDetailSanitizer {

    private static final String MASKED = "***";

    private final ObjectMapper objectMapper;

    public AuditDetailSanitizer(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String sanitize(Map<String, ?> detail) {
        Map<String, Object> sanitized = new LinkedHashMap<>();
        detail.forEach((key, value) -> sanitized.put(key, isSensitive(key) ? MASKED : sanitizeValue(value)));
        try {
            return objectMapper.writeValueAsString(sanitized);
        } catch (Exception exception) {
            throw new IllegalArgumentException("audit detail cannot be serialized", exception);
        }
    }

    public JsonNode parse(String detailJson) {
        if (detailJson == null || detailJson.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readTree(detailJson);
        } catch (Exception exception) {
            return objectMapper.getNodeFactory().textNode("unavailable");
        }
    }

    private Object sanitizeValue(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> nested = new LinkedHashMap<>();
            map.forEach((key, nestedValue) -> {
                String nestedKey = String.valueOf(key);
                nested.put(nestedKey, isSensitive(nestedKey) ? MASKED : sanitizeValue(nestedValue));
            });
            return nested;
        }
        if (value instanceof JsonNode node) {
            return objectMapper.convertValue(node, Object.class);
        }
        return value;
    }

    private boolean isSensitive(String key) {
        String normalized = key.toLowerCase(Locale.ROOT).replace("_", "").replace("-", "");
        return normalized.contains("password")
                || normalized.contains("token")
                || normalized.contains("authorization")
                || normalized.contains("cookie")
                || normalized.contains("identitycard")
                || normalized.contains("idcard")
                || normalized.contains("bankcard");
    }
}
