package com.enterprisehub.application.vo;

import com.enterprisehub.application.domain.WorkflowDefinitionStatus;
import java.time.LocalDateTime;
import java.util.List;

public record WorkflowDefinitionVo(
        Long id,
        String definitionCode,
        String definitionName,
        String businessType,
        Integer versionNo,
        WorkflowDefinitionStatus status,
        String description,
        Long createdBy,
        LocalDateTime publishedAt,
        List<WorkflowNodeVo> nodes
) {
}
