package com.enterprisehub.security.user.vo;

public record PermissionVo(
        Long id,
        String permissionCode,
        String permissionName,
        String resourceType,
        String httpMethod,
        String pathPattern,
        String description
) {
}
