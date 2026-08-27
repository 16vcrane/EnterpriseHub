package com.enterprisehub.application.vo;

import com.enterprisehub.application.domain.ApprovalAction;
import java.time.LocalDateTime;

public record ApprovalRecordVo(
        Long id,
        Long taskId,
        Long operatorId,
        ApprovalAction action,
        String comment,
        String beforeStatus,
        String afterStatus,
        LocalDateTime createdAt
) {
}
