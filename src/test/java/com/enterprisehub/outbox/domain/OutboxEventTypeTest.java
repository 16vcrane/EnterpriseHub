package com.enterprisehub.outbox.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class OutboxEventTypeTest {

    @Test
    void usesTheSpecifiedApplicationAndExpenseRoutingKeys() {
        assertThat(OutboxEventType.APPLICATION_SUBMITTED.aggregateType()).isEqualTo("BUSINESS_APPLICATION");
        assertThat(OutboxEventType.APPLICATION_SUBMITTED.routingKey()).isEqualTo("enterprise.application.submitted");
        assertThat(OutboxEventType.EXPENSE_REIMBURSED.routingKey()).isEqualTo("enterprise.expense.reimbursed");
    }
}
