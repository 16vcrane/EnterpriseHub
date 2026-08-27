package com.enterprisehub.security.user.vo;

import com.enterprisehub.security.user.domain.DataScope;

public record RoleVo(
        Long id,
        String roleCode,
        String roleName,
        String description,
        DataScope dataScope,
        String status
) {
}
