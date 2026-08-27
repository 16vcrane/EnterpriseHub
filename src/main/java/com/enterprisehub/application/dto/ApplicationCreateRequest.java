package com.enterprisehub.application.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public record ApplicationCreateRequest(
        @NotBlank @Size(max = 32) String type,
        @NotBlank @Size(max = 200) String title,
        @DecimalMin(value = "0.00", inclusive = true) BigDecimal amount,
        @Pattern(regexp = "[A-Z]{3}", message = "currency must be a three-letter uppercase code") String currency,
        @Size(max = 20_000) String businessData,
        @Size(max = 50) List<Long> attachmentFileIds
) {
}
