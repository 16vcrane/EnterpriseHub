package com.enterprisehub.dashboard.vo;

import java.math.BigDecimal;

public record DashboardDepartmentVo(
        Long departmentId,
        String departmentName,
        Long applicationCount,
        BigDecimal totalAmount,
        Long completedCount
) {
}
