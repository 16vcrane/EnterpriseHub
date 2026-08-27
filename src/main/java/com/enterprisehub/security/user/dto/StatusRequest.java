package com.enterprisehub.security.user.dto;

import com.enterprisehub.security.user.domain.UserStatus;
import jakarta.validation.constraints.NotNull;

public record StatusRequest(@NotNull UserStatus status) {
}
