package com.enterprisehub.business.domain;

import com.enterprisehub.common.exception.BusinessException;
import com.enterprisehub.common.exception.ErrorCode;
import java.math.BigDecimal;
import java.util.Collection;

public final class ExpenseAmountRules {

    private ExpenseAmountRules() {
    }

    public static void requireTotalMatches(BigDecimal total, Collection<BigDecimal> itemAmounts) {
        BigDecimal expected = itemAmounts.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total == null || total.compareTo(expected) != 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "expense total must equal item amount sum");
        }
    }
}
