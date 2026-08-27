package com.enterprisehub.security.user.dto;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record RolePermissionRequest(@NotEmpty List<Long> permissionIds) {
}
