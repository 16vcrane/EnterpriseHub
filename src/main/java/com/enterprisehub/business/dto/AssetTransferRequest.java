package com.enterprisehub.business.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AssetTransferRequest(
        @NotNull Long toUserId,
        @NotBlank @Size(max = 500) String remark
) {
}
