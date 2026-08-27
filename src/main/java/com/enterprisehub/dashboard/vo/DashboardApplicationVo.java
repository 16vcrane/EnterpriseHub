package com.enterprisehub.dashboard.vo;

import java.math.BigDecimal;

public record DashboardApplicationVo(
        String type,
        Long totalCount,
        Long pendingCount,
        Long approvedCount,
        Long completedCount,
        BigDecimal totalAmount
) {
}
