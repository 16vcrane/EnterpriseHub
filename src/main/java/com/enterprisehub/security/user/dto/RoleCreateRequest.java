package com.enterprisehub.security.user.dto;

import com.enterprisehub.security.user.domain.DataScope;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record RoleCreateRequest(
        @NotBlank String roleCode,
        @NotBlank String roleName,
        String description,
        @NotNull DataScope dataScope
) {
}
