package com.enterprisehub.application.dto;

import com.enterprisehub.application.domain.WorkflowAssigneeType;
import com.enterprisehub.application.domain.WorkflowNodeType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record WorkflowNodeRequest(
        @NotBlank @Size(max = 64) String nodeCode,
        @NotBlank @Size(max = 100) String nodeName,
        @NotNull WorkflowNodeType nodeType,
        @Min(1) int sequenceNo,
        WorkflowAssigneeType assigneeType,
        @Size(max = 255) String assigneeValue,
        @Size(max = 500) String conditionExpression
) {
}
