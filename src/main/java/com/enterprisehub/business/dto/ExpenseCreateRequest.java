package com.enterprisehub.business.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.util.List;

public record ExpenseCreateRequest(
        @NotNull Long applicationId,
        @NotBlank String expenseType,
        @NotNull @DecimalMin(value = "0.01") BigDecimal totalAmount,
        @Pattern(regexp = "[A-Z]{3}", message = "currency must be a three-letter uppercase code") String currency,
        @NotEmpty @Valid List<ExpenseItemRequest> items
) {
}
