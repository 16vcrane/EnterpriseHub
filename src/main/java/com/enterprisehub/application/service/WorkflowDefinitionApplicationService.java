package com.enterprisehub.application.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.enterprisehub.application.domain.AmountCondition;
import com.enterprisehub.application.domain.WorkflowDefinitionStatus;
import com.enterprisehub.application.domain.WorkflowNodeType;
import com.enterprisehub.application.dto.WorkflowDefinitionCreateRequest;
import com.enterprisehub.application.dto.WorkflowNodeRequest;
import com.enterprisehub.application.entity.WorkflowDefinitionEntity;
import com.enterprisehub.application.entity.WorkflowNodeEntity;
import com.enterprisehub.application.mapper.WorkflowDefinitionMapper;
import com.enterprisehub.application.mapper.WorkflowNodeMapper;
import com.enterprisehub.application.vo.WorkflowDefinitionVo;
import com.enterprisehub.application.vo.WorkflowNodeVo;
import com.enterprisehub.common.exception.BusinessException;
import com.enterprisehub.common.exception.ErrorCode;
import com.enterprisehub.common.web.CurrentUser;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("!local")
public class WorkflowDefinitionApplicationService {

    private final WorkflowDefinitionMapper workflowDefinitionMapper;
    private final WorkflowNodeMapper workflowNodeMapper;

    public WorkflowDefinitionApplicationService(
            WorkflowDefinitionMapper workflowDefinitionMapper,
            WorkflowNodeMapper workflowNodeMapper
    ) {
        this.workflowDefinitionMapper = workflowDefinitionMapper;
        this.workflowNodeMapper = workflowNodeMapper;
    }

    public List<WorkflowDefinitionVo> list() {
        return workflowDefinitionMapper.selectList(new LambdaQueryWrapper<WorkflowDefinitionEntity>()
                        .orderByDesc(WorkflowDefinitionEntity::getCreatedAt)
                        .orderByDesc(WorkflowDefinitionEntity::getId))
                .stream()
                .map(this::toVo)
                .toList();
    }

    @Transactional
    public WorkflowDefinitionVo create(WorkflowDefinitionCreateRequest request, CurrentUser currentUser) {
        validateNodes(request.nodes());
        LocalDateTime now = LocalDateTime.now();
        WorkflowDefinitionEntity previous = workflowDefinitionMapper.selectOne(
                new LambdaQueryWrapper<WorkflowDefinitionEntity>()
                        .eq(WorkflowDefinitionEntity::getDefinitionCode, request.definitionCode())
                        .orderByDesc(WorkflowDefinitionEntity::getVersionNo)
                        .last("limit 1")
        );
        WorkflowDefinitionEntity entity = new WorkflowDefinitionEntity();
        entity.setDefinitionCode(request.definitionCode());
        entity.setDefinitionName(request.definitionName());
        entity.setBusinessType(request.businessType());
        entity.setVersionNo(previous == null ? 1 : previous.getVersionNo() + 1);
        entity.setStatus(WorkflowDefinitionStatus.DRAFT);
        entity.setDescription(request.description());
        entity.setCreatedBy(currentUser.id());
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        entity.setDeleted(0);
        try {
            workflowDefinitionMapper.insert(entity);
        } catch (DuplicateKeyException exception) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "workflow definition version already exists");
        }
        request.nodes().forEach(node -> workflowNodeMapper.insert(toEntity(entity.getId(), node, now)));
        return toVo(entity);
    }

    @Transactional
    public WorkflowDefinitionVo publish(Long id) {
        WorkflowDefinitionEntity entity = required(id);
        if (entity.getStatus() != WorkflowDefinitionStatus.DRAFT) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "workflow definition is already published");
        }
        validateNodes(workflowNodeMapper.selectByDefinitionId(id).stream().map(this::toRequest).toList());
        entity.setStatus(WorkflowDefinitionStatus.PUBLISHED);
        entity.setPublishedAt(LocalDateTime.now());
        entity.setUpdatedAt(entity.getPublishedAt());
        if (workflowDefinitionMapper.updateById(entity) != 1) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "workflow definition was modified by another request");
        }
        return toVo(entity);
    }

    private WorkflowDefinitionEntity required(Long id) {
        WorkflowDefinitionEntity entity = workflowDefinitionMapper.selectById(id);
        if (entity == null) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "workflow definition not found");
        }
        return entity;
    }

    private void validateNodes(List<WorkflowNodeRequest> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "workflow must contain nodes");
        }
        Set<String> nodeCodes = new HashSet<>();
        Set<Integer> sequences = new HashSet<>();
        long endCount = nodes.stream().filter(node -> node.nodeType() == WorkflowNodeType.END).count();
        long approvalCount = nodes.stream().filter(node -> node.nodeType() == WorkflowNodeType.APPROVAL).count();
        WorkflowNodeRequest lastNode = nodes.stream()
                .max(Comparator.comparingInt(WorkflowNodeRequest::sequenceNo))
                .orElseThrow();
        if (approvalCount == 0 || endCount != 1 || lastNode.nodeType() != WorkflowNodeType.END) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "workflow must end with exactly one END node");
        }
        for (WorkflowNodeRequest node : nodes) {
            if (!nodeCodes.add(node.nodeCode()) || !sequences.add(node.sequenceNo())) {
                throw new BusinessException(ErrorCode.VALIDATION_ERROR, "workflow node code and sequence must be unique");
            }
            if (node.nodeType() == WorkflowNodeType.APPROVAL
                    && (node.assigneeType() == null
                    || node.assigneeValue() == null
                    || node.assigneeValue().isBlank())) {
                throw new BusinessException(ErrorCode.VALIDATION_ERROR, "approval node assignee is required");
            }
            AmountCondition.matches(node.conditionExpression(), BigDecimal.ZERO);
        }
    }

    private WorkflowNodeEntity toEntity(Long definitionId, WorkflowNodeRequest request, LocalDateTime now) {
        WorkflowNodeEntity entity = new WorkflowNodeEntity();
        entity.setDefinitionId(definitionId);
        entity.setNodeCode(request.nodeCode());
        entity.setNodeName(request.nodeName());
        entity.setNodeType(request.nodeType());
        entity.setSequenceNo(request.sequenceNo());
        if (request.nodeType() == WorkflowNodeType.END) {
            entity.setAssigneeType(com.enterprisehub.application.domain.WorkflowAssigneeType.USER);
            entity.setAssigneeValue("SYSTEM");
            entity.setConditionExpression(null);
        } else {
            entity.setAssigneeType(request.assigneeType());
            entity.setAssigneeValue(request.assigneeValue());
            entity.setConditionExpression(request.conditionExpression());
        }
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        return entity;
    }

    private WorkflowNodeRequest toRequest(WorkflowNodeEntity entity) {
        return new WorkflowNodeRequest(
                entity.getNodeCode(),
                entity.getNodeName(),
                entity.getNodeType(),
                entity.getSequenceNo(),
                entity.getNodeType() == WorkflowNodeType.END ? null : entity.getAssigneeType(),
                entity.getNodeType() == WorkflowNodeType.END ? null : entity.getAssigneeValue(),
                entity.getNodeType() == WorkflowNodeType.END ? null : entity.getConditionExpression()
        );
    }

    private WorkflowDefinitionVo toVo(WorkflowDefinitionEntity entity) {
        List<WorkflowNodeVo> nodes = workflowNodeMapper.selectByDefinitionId(entity.getId()).stream()
                .map(node -> new WorkflowNodeVo(
                        node.getId(),
                        node.getNodeCode(),
                        node.getNodeName(),
                        node.getNodeType(),
                        node.getSequenceNo(),
                        node.getNodeType() == WorkflowNodeType.END ? null : node.getAssigneeType(),
                        node.getNodeType() == WorkflowNodeType.END ? null : node.getAssigneeValue(),
                        node.getNodeType() == WorkflowNodeType.END ? null : node.getConditionExpression()
                ))
                .toList();
        return new WorkflowDefinitionVo(
                entity.getId(),
                entity.getDefinitionCode(),
                entity.getDefinitionName(),
                entity.getBusinessType(),
                entity.getVersionNo(),
                entity.getStatus(),
                entity.getDescription(),
                entity.getCreatedBy(),
                entity.getPublishedAt(),
                nodes
        );
    }
}
