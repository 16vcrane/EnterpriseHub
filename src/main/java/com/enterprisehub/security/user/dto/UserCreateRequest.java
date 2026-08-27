package com.enterprisehub.security.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UserCreateRequest(
        @NotBlank String username,
        @NotBlank String password,
        @NotBlank String realName,
        String phone,
        @Email String email,
        @NotNull Long departmentId
) {
}
