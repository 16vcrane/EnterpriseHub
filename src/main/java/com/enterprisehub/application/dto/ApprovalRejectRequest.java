package com.enterprisehub.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ApprovalRejectRequest(
        @NotBlank @Size(max = 1000) String comment
) {
}
