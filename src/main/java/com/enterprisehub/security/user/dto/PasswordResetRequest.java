package com.enterprisehub.security.user.dto;

import jakarta.validation.constraints.NotBlank;

public record PasswordResetRequest(@NotBlank String password) {
}
