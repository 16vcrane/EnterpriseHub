package com.enterprisehub.export.vo;

import com.enterprisehub.export.domain.ExportTaskStatus;
import com.enterprisehub.export.domain.ExportType;
import java.time.LocalDateTime;

public record ExportTaskVo(
        Long id,
        String taskNo,
        ExportType exportType,
        ExportTaskStatus status,
        String fileName,
        String errorMessage,
        LocalDateTime completedAt,
        LocalDateTime createdAt
) {
}
