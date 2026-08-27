package com.enterprisehub.security.user.dto;

import jakarta.validation.constraints.NotBlank;

public record DepartmentUpdateRequest(
        Long parentId,
        @NotBlank String deptName,
        Long leaderId,
        Integer sortNo
) {
}
