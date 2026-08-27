package com.enterprisehub.business.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record AssetCreateRequest(
        @NotBlank @Size(max = 200) String assetName,
        @NotBlank @Size(max = 64) String categoryCode,
        @Size(max = 128) String serialNo,
        @NotNull @DecimalMin(value = "0.01") BigDecimal purchaseAmount,
        LocalDate purchaseDate,
        @Size(max = 255) String location,
        Long departmentId
) {
}
