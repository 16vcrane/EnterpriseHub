package com.enterprisehub.ai.service;

import com.enterprisehub.ai.domain.SafeQueryCode;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class SafeQueryIntentResolver {

    public Optional<SafeQueryCode> resolve(String question) {
        String normalized = question == null ? "" : question.toLowerCase(Locale.ROOT);
        if (normalized.contains("合同") && containsAny(normalized, "到期", "过期", "expiring")) {
            return Optional.of(SafeQueryCode.CONTRACT_EXPIRING_COUNT);
        }
        if (containsAny(normalized, "资产", "asset") && containsAny(normalized, "状态", "status")) {
            return Optional.of(SafeQueryCode.ASSET_STATUS_SUMMARY);
        }
        if (containsAny(normalized, "费用", "报销", "expense") && containsAny(normalized, "月", "month")) {
            return Optional.of(SafeQueryCode.EXPENSE_AMOUNT_BY_MONTH);
        }
        if (containsAny(normalized, "申请", "application")
                && containsAny(normalized, "部门", "department")
                && containsAny(normalized, "数量", "数", "count")) {
            return Optional.of(SafeQueryCode.APPLICATION_COUNT_BY_DEPARTMENT);
        }
        if (containsAny(normalized, "申请", "application")
                && containsAny(normalized, "类型", "type")
                && containsAny(normalized, "金额", "amount")) {
            return Optional.of(SafeQueryCode.APPLICATION_AMOUNT_BY_TYPE);
        }
        return Optional.empty();
    }

    private boolean containsAny(String value, String... candidates) {
        for (String candidate : candidates) {
            if (value.contains(candidate)) {
                return true;
            }
        }
        return false;
    }
}
