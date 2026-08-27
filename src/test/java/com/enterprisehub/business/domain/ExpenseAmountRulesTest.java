package com.enterprisehub.business.domain;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.enterprisehub.common.exception.BusinessException;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class ExpenseAmountRulesTest {

    @Test
    void acceptsExactBigDecimalItemSum() {
        assertThatCode(() -> ExpenseAmountRules.requireTotalMatches(
                new BigDecimal("100.00"),
                List.of(new BigDecimal("32.15"), new BigDecimal("67.85"))
        )).doesNotThrowAnyException();
    }

    @Test
    void rejectsMismatchedExpenseTotal() {
        assertThatThrownBy(() -> ExpenseAmountRules.requireTotalMatches(
                new BigDecimal("100.01"),
                List.of(new BigDecimal("32.15"), new BigDecimal("67.85"))
        )).isInstanceOf(BusinessException.class);
    }
}
