package com.enterprisehub.common.web;

import com.enterprisehub.security.user.domain.DataScope;
import java.util.Set;

public record CurrentUser(
        Long id,
        String username,
        String realName,
        Long departmentId,
        String departmentName,
        String sessionId,
        DataScope dataScope,
        Set<String> permissions,
        Set<String> roles
) {
}
