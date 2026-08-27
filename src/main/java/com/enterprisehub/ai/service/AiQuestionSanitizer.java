package com.enterprisehub.ai.service;

import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class AiQuestionSanitizer {

    private static final Pattern SENSITIVE_ASSIGNMENT = Pattern.compile(
            "(?i)\\b(password|token|authorization|cookie)\\s*[:=]\\s*([^\\s,;]+)"
    );
    private static final Pattern BEARER_TOKEN = Pattern.compile("(?i)bearer\\s+[A-Za-z0-9._-]+");
    private static final Pattern CARD_NUMBER = Pattern.compile("(?<!\\d)\\d{16,19}(?!\\d)");

    public String sanitize(String question) {
        String sanitized = question == null ? "" : question.trim();
        sanitized = SENSITIVE_ASSIGNMENT.matcher(sanitized).replaceAll("$1=***");
        sanitized = BEARER_TOKEN.matcher(sanitized).replaceAll("Bearer ***");
        return CARD_NUMBER.matcher(sanitized).replaceAll("***");
    }
}
