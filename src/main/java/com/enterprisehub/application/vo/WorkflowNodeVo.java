package com.enterprisehub.application.vo;

import com.enterprisehub.application.domain.WorkflowAssigneeType;
import com.enterprisehub.application.domain.WorkflowNodeType;

public record WorkflowNodeVo(
        Long id,
        String nodeCode,
        String nodeName,
        WorkflowNodeType nodeType,
        Integer sequenceNo,
        WorkflowAssigneeType assigneeType,
        String assigneeValue,
        String conditionExpression
) {
}
