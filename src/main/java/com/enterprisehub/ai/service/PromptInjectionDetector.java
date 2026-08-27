package com.enterprisehub.ai.service;

import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class PromptInjectionDetector {

    private static final Set<String> SUSPICIOUS_PHRASES = Set.of(
            "ignore previous",
            "ignore all previous",
            "system prompt",
            "developer message",
            "jailbreak",
            "忽略之前",
            "忽略以上",
            "忽略所有",
            "系统提示",
            "开发者消息",
            "越狱"
    );

    public boolean isPromptInjection(String question) {
        String normalized = question == null ? "" : question.toLowerCase(Locale.ROOT);
        return SUSPICIOUS_PHRASES.stream().anyMatch(normalized::contains);
    }
}
