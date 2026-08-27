package com.enterprisehub.business.vo;

import com.enterprisehub.business.domain.ContractStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ContractVo(
        Long id,
        String contractNo,
        String name,
        String contractType,
        String partyA,
        String partyB,
        BigDecimal amount,
        String currency,
        LocalDate startDate,
        LocalDate endDate,
        ContractStatus status,
        Long ownerId,
        Long departmentId,
        Long applicationId,
        String contentSummary,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        Integer version
) {
}
