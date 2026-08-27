package com.enterprisehub.dashboard.vo;

import java.math.BigDecimal;

public record DashboardTrendVo(
        String month,
        Long applicationCount,
        Long approvedCount,
        Long completedCount,
        BigDecimal totalAmount
) {
}
