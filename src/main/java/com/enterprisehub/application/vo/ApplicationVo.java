package com.enterprisehub.application.vo;

import com.enterprisehub.application.domain.ApplicationStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ApplicationVo(
        Long id,
        String applicationNo,
        String type,
        String title,
        Long applicantId,
        Long departmentId,
        BigDecimal amount,
        String currency,
        ApplicationStatus status,
        String currentNodeCode,
        String businessData,
        LocalDateTime submittedAt,
        LocalDateTime completedAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        Integer version
) {
}
