package com.enterprisehub.application.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.enterprisehub.common.exception.BusinessException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class AmountConditionTest {

    @Test
    void routesAllThreeConfiguredAmountBands() {
        assertThat(AmountCondition.matches("AMOUNT_LE_10000", new BigDecimal("10000.00"))).isTrue();
        assertThat(AmountCondition.matches(
                "AMOUNT_GT_10000_AND_LE_100000",
                new BigDecimal("10000.01")
        )).isTrue();
        assertThat(AmountCondition.matches(
                "AMOUNT_GT_10000_AND_LE_100000",
                new BigDecimal("100000.00")
        )).isTrue();
        assertThat(AmountCondition.matches("AMOUNT_GT_100000", new BigDecimal("100000.01"))).isTrue();
    }

    @Test
    void rejectsUnregisteredExpressions() {
        assertThatThrownBy(() -> AmountCondition.matches("amount > 1", BigDecimal.ONE))
                .isInstanceOf(BusinessException.class);
    }
}
