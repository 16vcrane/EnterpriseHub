package com.enterprisehub.application.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.enterprisehub.application.domain.AmountCondition;
import com.enterprisehub.application.domain.ApplicationStateMachine;
import com.enterprisehub.application.domain.ApplicationStatus;
import com.enterprisehub.application.domain.ApprovalTaskStatus;
import com.enterprisehub.application.domain.WorkflowAssigneeType;
import com.enterprisehub.application.domain.WorkflowDefinitionStatus;
import com.enterprisehub.application.domain.WorkflowInstanceStatus;
import com.enterprisehub.application.domain.WorkflowNodeType;
import com.enterprisehub.application.dto.ApplicationCreateRequest;
import com.enterprisehub.application.dto.ApplicationUpdateRequest;
import com.enterprisehub.application.entity.ApplicationAttachmentEntity;
import com.enterprisehub.application.entity.BusinessApplicationEntity;
import com.enterprisehub.application.entity.FileObjectEntity;
import com.enterprisehub.application.entity.WorkflowDefinitionEntity;
import com.enterprisehub.application.entity.WorkflowInstanceEntity;
import com.enterprisehub.application.entity.WorkflowNodeEntity;
import com.enterprisehub.application.mapper.ApplicationAttachmentMapper;
import com.enterprisehub.application.mapper.BusinessApplicationMapper;
import com.enterprisehub.application.mapper.FileObjectMapper;
import com.enterprisehub.application.mapper.WorkflowDefinitionMapper;
import com.enterprisehub.application.mapper.WorkflowInstanceMapper;
import com.enterprisehub.application.mapper.WorkflowNodeMapper;
import com.enterprisehub.application.vo.ApplicationDetailVo;
import com.enterprisehub.application.vo.ApplicationVo;
import com.enterprisehub.application.vo.AttachmentVo;
import com.enterprisehub.application.vo.ApprovalRecordVo;
import com.enterprisehub.common.api.PageResponse;
import com.enterprisehub.common.exception.BusinessException;
import com.enterprisehub.common.exception.ErrorCode;
import com.enterprisehub.common.web.CurrentUser;
import com.enterprisehub.outbox.domain.OutboxEventType;
import com.enterprisehub.outbox.service.OutboxEventService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.enterprisehub.security.user.domain.DataScope;
import com.enterprisehub.security.user.mapper.DepartmentMapper;
import com.enterprisehub.security.user.mapper.UserMapper;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("!local")
public class ApplicationApplicationService {

    private final BusinessApplicationMapper applicationMapper;
    private final ApplicationAttachmentMapper attachmentMapper;
    private final FileObjectMapper fileObjectMapper;
    private final WorkflowDefinitionMapper workflowDefinitionMapper;
    private final WorkflowNodeMapper workflowNodeMapper;
    private final WorkflowInstanceMapper workflowInstanceMapper;
    private final ApprovalApplicationService approvalService;
    private final BusinessNumberGenerator businessNumberGenerator;
    private final DepartmentMapper departmentMapper;
    private final UserMapper userMapper;
    private final ObjectMapper objectMapper;
    private final OutboxEventService outboxEventService;

    public ApplicationApplicationService(
            BusinessApplicationMapper applicationMapper,
            ApplicationAttachmentMapper attachmentMapper,
            FileObjectMapper fileObjectMapper,
            WorkflowDefinitionMapper workflowDefinitionMapper,
            WorkflowNodeMapper workflowNodeMapper,
            WorkflowInstanceMapper workflowInstanceMapper,
            ApprovalApplicationService approvalService,
            BusinessNumberGenerator businessNumberGenerator,
            DepartmentMapper departmentMapper,
            UserMapper userMapper,
            ObjectMapper objectMapper,
            OutboxEventService outboxEventService
    ) {
        this.applicationMapper = applicationMapper;
        this.attachmentMapper = attachmentMapper;
        this.fileObjectMapper = fileObjectMapper;
        this.workflowDefinitionMapper = workflowDefinitionMapper;
        this.workflowNodeMapper = workflowNodeMapper;
        this.workflowInstanceMapper = workflowInstanceMapper;
        this.approvalService = approvalService;
        this.businessNumberGenerator = businessNumberGenerator;
        this.departmentMapper = departmentMapper;
        this.userMapper = userMapper;
        this.objectMapper = objectMapper;
        this.outboxEventService = outboxEventService;
    }

    public PageResponse<ApplicationVo> page(
            int page,
            int size,
            String type,
            ApplicationStatus status,
            Long departmentId,
            Long applicantId,
            CurrentUser currentUser
    ) {
        Page<BusinessApplicationEntity> result = new Page<>(page, size);
        LambdaQueryWrapper<BusinessApplicationEntity> query = new LambdaQueryWrapper<BusinessApplicationEntity>()
                .eq(type != null && !type.isBlank(), BusinessApplicationEntity::getType, type)
                .eq(status != null, BusinessApplicationEntity::getStatus, status)
                .eq(departmentId != null, BusinessApplicationEntity::getDepartmentId, departmentId)
                .eq(applicantId != null, BusinessApplicationEntity::getApplicantId, applicantId)
                .orderByDesc(BusinessApplicationEntity::getCreatedAt)
                .orderByDesc(BusinessApplicationEntity::getId);
        applyDataScope(query, currentUser);
        Page<BusinessApplicationEntity> records = applicationMapper.selectPage(result, query);
        return PageResponse.of(records.getRecords().stream().map(this::toVo).toList(), records.getTotal(), page, size);
    }

    public ApplicationDetailVo get(Long id, CurrentUser currentUser) {
        BusinessApplicationEntity application = requiredAccessible(id, currentUser);
        List<ApplicationAttachmentEntity> links = attachmentMapper.selectList(
                new LambdaQueryWrapper<ApplicationAttachmentEntity>()
                        .eq(ApplicationAttachmentEntity::getApplicationId, id)
                        .orderByAsc(ApplicationAttachmentEntity::getId)
        );
        Map<Long, FileObjectEntity> files = links.isEmpty()
                ? Map.of()
                : fileObjectMapper.selectBatchIds(links.stream().map(ApplicationAttachmentEntity::getFileId).toList())
                        .stream()
                        .collect(Collectors.toMap(FileObjectEntity::getId, Function.identity()));
        List<AttachmentVo> attachments = links.stream()
                .map(link -> files.get(link.getFileId()))
                .filter(java.util.Objects::nonNull)
                .map(file -> new AttachmentVo(
                        file.getId(),
                        file.getFileKey(),
                        file.getFileName(),
                        file.getContentType(),
                        file.getFileSize(),
                        "GENERAL"
                ))
                .toList();
        List<ApprovalRecordVo> records = approvalService.historyForApplication(id);
        return new ApplicationDetailVo(toVo(application), attachments, records);
    }

    @Transactional
    public ApplicationVo create(ApplicationCreateRequest request, CurrentUser currentUser) {
        validateBusinessData(request.businessData());
        LocalDateTime now = LocalDateTime.now();
        BusinessApplicationEntity entity = new BusinessApplicationEntity();
        entity.setApplicationNo(businessNumberGenerator.nextApplicationNo());
        entity.setType(request.type());
        entity.setTitle(request.title());
        entity.setApplicantId(currentUser.id());
        entity.setDepartmentId(currentUser.departmentId());
        entity.setAmount(request.amount());
        entity.setCurrency(request.currency() == null || request.currency().isBlank() ? "CNY" : request.currency());
        entity.setStatus(ApplicationStatus.DRAFT);
        entity.setBusinessData(request.businessData());
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        entity.setDeleted(0);
        entity.setVersion(0);
        applicationMapper.insert(entity);
        replaceAttachments(entity.getId(), request.attachmentFileIds(), currentUser.id(), now);
        return toVo(entity);
    }

    @Transactional
    public ApplicationVo update(Long id, ApplicationUpdateRequest request, CurrentUser currentUser) {
        validateBusinessData(request.businessData());
        BusinessApplicationEntity entity = requiredAccessible(id, currentUser);
        requireOwner(entity, currentUser);
        ApplicationStateMachine.requireEditable(entity.getStatus());
        if (entity.getStatus() == ApplicationStatus.REJECTED) {
            entity.setStatus(ApplicationStateMachine.returnToDraft(entity.getStatus()));
            entity.setCurrentNodeCode(null);
        }
        entity.setType(request.type());
        entity.setTitle(request.title());
        entity.setAmount(request.amount());
        entity.setCurrency(request.currency() == null || request.currency().isBlank() ? "CNY" : request.currency());
        entity.setBusinessData(request.businessData());
        entity.setUpdatedAt(LocalDateTime.now());
        updateApplication(entity);
        replaceAttachments(entity.getId(), request.attachmentFileIds(), currentUser.id(), entity.getUpdatedAt());
        return toVo(entity);
    }

    @Transactional
    public void delete(Long id, CurrentUser currentUser) {
        BusinessApplicationEntity entity = requiredAccessible(id, currentUser);
        requireOwner(entity, currentUser);
        ApplicationStateMachine.requireDeletable(entity.getStatus());
        if (applicationMapper.deleteById(id) != 1) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "application was modified by another request");
        }
    }

    @Transactional
    public ApplicationVo submit(Long id, CurrentUser currentUser) {
        BusinessApplicationEntity application = requiredAccessible(id, currentUser);
        requireOwner(application, currentUser);
        application.setStatus(ApplicationStateMachine.startSubmission(application.getStatus()));
        application.setSubmittedAt(LocalDateTime.now());
        application.setUpdatedAt(application.getSubmittedAt());
        updateApplication(application);

        WorkflowDefinitionEntity definition =
                workflowDefinitionMapper.selectLatestPublishedByBusinessType(application.getType());
        if (definition == null || definition.getStatus() != WorkflowDefinitionStatus.PUBLISHED) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "no published workflow found for application type");
        }
        List<WorkflowNodeEntity> nodes = workflowNodeMapper.selectByDefinitionId(definition.getId());
        WorkflowNodeEntity firstNode = findEligibleNode(nodes, 0, application);
        if (firstNode == null) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "workflow has no matching node");
        }

        WorkflowInstanceEntity instance = workflowInstanceMapper.selectByApplicationId(application.getId());
        if (instance == null) {
            instance = new WorkflowInstanceEntity();
            instance.setInstanceNo(businessNumberGenerator.nextWorkflowInstanceNo());
            instance.setApplicationId(application.getId());
            instance.setCreatedAt(application.getSubmittedAt());
            instance.setVersion(0);
        }
        instance.setDefinitionId(definition.getId());
        instance.setStatus(WorkflowInstanceStatus.PROCESSING);
        instance.setStartedAt(application.getSubmittedAt());
        instance.setCurrentNodeCode(firstNode.getNodeCode());
        instance.setFinishedAt(null);
        instance.setUpdatedAt(application.getSubmittedAt());
        if (instance.getId() == null) {
            workflowInstanceMapper.insert(instance);
        } else if (workflowInstanceMapper.updateById(instance) != 1) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "workflow was modified by another request");
        }

        application.setStatus(ApplicationStateMachine.startWorkflow(application.getStatus()));
        application.setCurrentNodeCode(firstNode.getNodeCode());
        application.setUpdatedAt(LocalDateTime.now());
        updateApplication(application);
        if (firstNode.getNodeType() == WorkflowNodeType.END) {
            approvalService.completeWithoutApproval(application, instance);
        } else {
            approvalService.createTask(instance, application, firstNode);
        }
        outboxEventService.record(
                OutboxEventType.APPLICATION_SUBMITTED,
                application.getId(),
                Map.of(
                        "applicationId", application.getId(),
                        "applicationNo", application.getApplicationNo(),
                        "applicantId", application.getApplicantId(),
                        "type", application.getType()
                )
        );
        return toVo(application);
    }

    @Transactional
    public ApplicationVo cancel(Long id, CurrentUser currentUser) {
        BusinessApplicationEntity application = requiredAccessible(id, currentUser);
        requireOwner(application, currentUser);
        application.setStatus(ApplicationStateMachine.cancel(application.getStatus()));
        application.setCurrentNodeCode(null);
        application.setUpdatedAt(LocalDateTime.now());
        updateApplication(application);
        approvalService.cancelActiveTasksAndWorkflow(application, currentUser.id());
        return toVo(application);
    }

    WorkflowNodeEntity findEligibleNode(
            List<WorkflowNodeEntity> nodes,
            int sequenceExclusive,
            BusinessApplicationEntity application
    ) {
        return nodes.stream()
                .filter(node -> node.getSequenceNo() > sequenceExclusive)
                .filter(node -> AmountCondition.matches(node.getConditionExpression(), application.getAmount()))
                .findFirst()
                .orElse(null);
    }

    void updateApplication(BusinessApplicationEntity entity) {
        if (applicationMapper.updateById(entity) != 1) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "application was modified by another request");
        }
    }

    private void replaceAttachments(Long applicationId, Collection<Long> requestedIds, Long ownerId, LocalDateTime now) {
        List<Long> fileIds = requestedIds == null ? List.of() : new LinkedHashSet<>(requestedIds).stream().toList();
        if (!fileIds.isEmpty()) {
            List<FileObjectEntity> files = fileObjectMapper.selectBatchIds(fileIds);
            if (files.size() != fileIds.size() || files.stream().anyMatch(file -> !ownerId.equals(file.getUploaderId()))) {
                throw new BusinessException(ErrorCode.FORBIDDEN, "attachments must be active files uploaded by the applicant");
            }
        }
        attachmentMapper.delete(new LambdaQueryWrapper<ApplicationAttachmentEntity>()
                .eq(ApplicationAttachmentEntity::getApplicationId, applicationId));
        for (Long fileId : fileIds) {
            ApplicationAttachmentEntity link = new ApplicationAttachmentEntity();
            link.setApplicationId(applicationId);
            link.setFileId(fileId);
            link.setAttachmentType("GENERAL");
            link.setCreatedAt(now);
            attachmentMapper.insert(link);
        }
    }

    private BusinessApplicationEntity requiredAccessible(Long id, CurrentUser currentUser) {
        BusinessApplicationEntity entity = applicationMapper.selectById(id);
        if (entity == null || !canAccess(entity, currentUser)) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "application not found");
        }
        return entity;
    }

    private void applyDataScope(LambdaQueryWrapper<BusinessApplicationEntity> query, CurrentUser currentUser) {
        if (currentUser.dataScope() == DataScope.ALL) {
            return;
        }
        if (currentUser.dataScope() == DataScope.SELF) {
            query.eq(BusinessApplicationEntity::getApplicantId, currentUser.id());
            return;
        }
        query.in(BusinessApplicationEntity::getDepartmentId,
                departmentMapper.selectDescendantIds(currentUser.departmentId()));
    }

    private boolean canAccess(BusinessApplicationEntity entity, CurrentUser currentUser) {
        if (currentUser.dataScope() == DataScope.ALL) {
            return true;
        }
        if (currentUser.dataScope() == DataScope.SELF) {
            return currentUser.id().equals(entity.getApplicantId());
        }
        return departmentMapper.selectDescendantIds(currentUser.departmentId()).contains(entity.getDepartmentId());
    }

    private void requireOwner(BusinessApplicationEntity entity, CurrentUser currentUser) {
        if (!currentUser.id().equals(entity.getApplicantId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "only the applicant can change this application");
        }
    }

    private void validateBusinessData(String businessData) {
        if (businessData == null || businessData.isBlank()) {
            return;
        }
        try {
            objectMapper.readTree(businessData);
        } catch (JsonProcessingException exception) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "businessData must be valid JSON");
        }
    }

    private ApplicationVo toVo(BusinessApplicationEntity entity) {
        return new ApplicationVo(
                entity.getId(),
                entity.getApplicationNo(),
                entity.getType(),
                entity.getTitle(),
                entity.getApplicantId(),
                entity.getDepartmentId(),
                entity.getAmount(),
                entity.getCurrency(),
                entity.getStatus(),
                entity.getCurrentNodeCode(),
                entity.getBusinessData(),
                entity.getSubmittedAt(),
                entity.getCompletedAt(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getVersion()
        );
    }
}
