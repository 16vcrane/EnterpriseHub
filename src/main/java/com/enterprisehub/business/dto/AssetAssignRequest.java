package com.enterprisehub.business.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record AssetAssignRequest(
        @NotNull Long toUserId,
        @NotNull Long applicationId,
        LocalDate expectedReturnDate,
        @NotBlank @Size(max = 500) String reason
) {
}
