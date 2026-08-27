package com.enterprisehub.business.vo;

import com.enterprisehub.business.domain.ExpenseFinanceStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ExpenseVo(
        Long id,
        Long applicationId,
        String expenseNo,
        String expenseType,
        BigDecimal totalAmount,
        String currency,
        Integer invoiceCount,
        ExpenseFinanceStatus financeStatus,
        LocalDateTime reimbursementAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        Integer version
) {
}
