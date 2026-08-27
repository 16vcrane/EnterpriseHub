package com.enterprisehub.business.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record ContractCreateRequest(
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Size(max = 32) String contractType,
        @NotBlank @Size(max = 200) String partyA,
        @NotBlank @Size(max = 200) String partyB,
        @NotNull @DecimalMin(value = "0.01") BigDecimal amount,
        @Pattern(regexp = "[A-Z]{3}", message = "currency must be a three-letter uppercase code") String currency,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        Long applicationId,
        @Size(max = 1000) String contentSummary
) {
}
