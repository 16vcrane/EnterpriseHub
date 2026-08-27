package com.enterprisehub.application.vo;

import com.enterprisehub.application.domain.ApprovalTaskStatus;
import java.time.LocalDateTime;

public record ApprovalTaskVo(
        Long id,
        String taskNo,
        Long applicationId,
        String applicationNo,
        String applicationTitle,
        String applicationType,
        Long nodeId,
        Long assigneeId,
        String assigneeRoleCode,
        ApprovalTaskStatus status,
        LocalDateTime claimedAt,
        LocalDateTime completedAt,
        LocalDateTime dueAt,
        LocalDateTime createdAt
) {
}
