package com.enterprisehub.security.user.vo;

import com.enterprisehub.security.user.domain.DataScope;
import java.util.Set;

public record CurrentUserVo(
        Long id,
        String username,
        String realName,
        Long departmentId,
        String departmentName,
        DataScope dataScope,
        Set<String> permissions,
        Set<String> roles
) {
}
