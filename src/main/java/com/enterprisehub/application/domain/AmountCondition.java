package com.enterprisehub.application.domain;

import com.enterprisehub.common.exception.BusinessException;
import com.enterprisehub.common.exception.ErrorCode;
import java.math.BigDecimal;

public enum AmountCondition {
    AMOUNT_LE_10000 {
        @Override
        public boolean matches(BigDecimal amount) {
            return normalized(amount).compareTo(BigDecimal.valueOf(10_000)) <= 0;
        }
    },
    AMOUNT_GT_10000_AND_LE_100000 {
        @Override
        public boolean matches(BigDecimal amount) {
            BigDecimal value = normalized(amount);
            return value.compareTo(BigDecimal.valueOf(10_000)) > 0
                    && value.compareTo(BigDecimal.valueOf(100_000)) <= 0;
        }
    },
    AMOUNT_GT_100000 {
        @Override
        public boolean matches(BigDecimal amount) {
            return normalized(amount).compareTo(BigDecimal.valueOf(100_000)) > 0;
        }
    };

    public abstract boolean matches(BigDecimal amount);

    public static boolean matches(String expression, BigDecimal amount) {
        if (expression == null || expression.isBlank()) {
            return true;
        }
        try {
            return valueOf(expression).matches(amount);
        } catch (IllegalArgumentException exception) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_ERROR,
                    "unsupported workflow amount condition"
            );
        }
    }

    private static BigDecimal normalized(BigDecimal amount) {
        return amount == null ? BigDecimal.ZERO : amount;
    }
}
