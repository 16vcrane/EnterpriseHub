package com.enterprisehub.security.user.vo;

import com.enterprisehub.security.user.domain.UserStatus;
import java.util.Set;

public record UserVo(
        Long id,
        String username,
        String realName,
        String phone,
        String email,
        Long departmentId,
        String departmentName,
        UserStatus status,
        Set<String> roles,
        Set<String> permissions
) {
}
