package com.enterprisehub.audit.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AuditDetailSanitizerTest {

    private final AuditDetailSanitizer sanitizer = new AuditDetailSanitizer(new ObjectMapper());

    @Test
    void masksSensitiveFieldsIncludingNestedValues() {
        String result = sanitizer.sanitize(Map.of(
                "username", "alice",
                "password", "secret",
                "Authorization", "Bearer access-token",
                "nested", Map.of("bankCard", "6222020202020202", "action", "CREATE")
        ));

        assertThat(result)
                .contains("\"username\":\"alice\"")
                .contains("\"action\":\"CREATE\"")
                .contains("\"password\":\"***\"")
                .contains("\"Authorization\":\"***\"")
                .contains("\"bankCard\":\"***\"")
                .doesNotContain("secret")
                .doesNotContain("access-token")
                .doesNotContain("6222020202020202");
    }
}
