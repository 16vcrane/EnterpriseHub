package com.enterprisehub.business.vo;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ExpenseItemVo(
        Long id,
        LocalDate expenseDate,
        String categoryCode,
        String description,
        BigDecimal amount,
        Long invoiceFileId
) {
}
