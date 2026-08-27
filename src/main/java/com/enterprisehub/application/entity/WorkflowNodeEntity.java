package com.enterprisehub.application.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.enterprisehub.application.domain.WorkflowAssigneeType;
import com.enterprisehub.application.domain.WorkflowNodeType;
import java.time.LocalDateTime;

@TableName("workflow_node")
public class WorkflowNodeEntity {

    @TableId
    private Long id;
    private Long definitionId;
    private String nodeCode;
    private String nodeName;
    private WorkflowNodeType nodeType;
    private Integer sequenceNo;
    private WorkflowAssigneeType assigneeType;
    private String assigneeValue;
    private String conditionExpression;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getDefinitionId() { return definitionId; }
    public void setDefinitionId(Long definitionId) { this.definitionId = definitionId; }
    public String getNodeCode() { return nodeCode; }
    public void setNodeCode(String nodeCode) { this.nodeCode = nodeCode; }
    public String getNodeName() { return nodeName; }
    public void setNodeName(String nodeName) { this.nodeName = nodeName; }
    public WorkflowNodeType getNodeType() { return nodeType; }
    public void setNodeType(WorkflowNodeType nodeType) { this.nodeType = nodeType; }
    public Integer getSequenceNo() { return sequenceNo; }
    public void setSequenceNo(Integer sequenceNo) { this.sequenceNo = sequenceNo; }
    public WorkflowAssigneeType getAssigneeType() { return assigneeType; }
    public void setAssigneeType(WorkflowAssigneeType assigneeType) { this.assigneeType = assigneeType; }
    public String getAssigneeValue() { return assigneeValue; }
    public void setAssigneeValue(String assigneeValue) { this.assigneeValue = assigneeValue; }
    public String getConditionExpression() { return conditionExpression; }
    public void setConditionExpression(String conditionExpression) { this.conditionExpression = conditionExpression; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
