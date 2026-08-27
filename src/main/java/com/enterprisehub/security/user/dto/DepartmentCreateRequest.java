package com.enterprisehub.security.user.dto;

import jakarta.validation.constraints.NotBlank;

public record DepartmentCreateRequest(
        Long parentId,
        @NotBlank String deptCode,
        @NotBlank String deptName,
        Long leaderId,
        Integer sortNo
) {
}
