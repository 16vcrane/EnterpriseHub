package com.enterprisehub.dashboard.vo;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DashboardOverviewVo(
        LocalDate date,
        long applicationCount,
        long pendingApplicationCount,
        long approvedApplicationCount,
        long completedApplicationCount,
        BigDecimal applicationAmount,
        BigDecimal reimbursedAmount,
        long inUseAssetCount,
        long activeContractCount
) {
}
