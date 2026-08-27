package com.enterprisehub.application.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.enterprisehub.application.domain.AmountCondition;
import com.enterprisehub.application.domain.ApplicationStateMachine;
import com.enterprisehub.application.domain.ApplicationStatus;
import com.enterprisehub.application.domain.ApprovalAction;
import com.enterprisehub.application.domain.ApprovalTaskStatus;
import com.enterprisehub.application.domain.WorkflowAssigneeType;
import com.enterprisehub.application.domain.WorkflowInstanceStatus;
import com.enterprisehub.application.domain.WorkflowNodeType;
import com.enterprisehub.application.dto.ApprovalActionRequest;
import com.enterprisehub.application.dto.ApprovalRejectRequest;
import com.enterprisehub.application.entity.ApprovalRecordEntity;
import com.enterprisehub.application.entity.ApprovalTaskEntity;
import com.enterprisehub.application.entity.BusinessApplicationEntity;
import com.enterprisehub.application.entity.WorkflowInstanceEntity;
import com.enterprisehub.application.entity.WorkflowNodeEntity;
import com.enterprisehub.application.mapper.ApprovalRecordMapper;
import com.enterprisehub.application.mapper.ApprovalTaskMapper;
import com.enterprisehub.application.mapper.BusinessApplicationMapper;
import com.enterprisehub.application.mapper.WorkflowInstanceMapper;
import com.enterprisehub.application.mapper.WorkflowNodeMapper;
import com.enterprisehub.application.vo.ApprovalRecordVo;
import com.enterprisehub.application.vo.ApprovalTaskVo;
import com.enterprisehub.common.api.PageResponse;
import com.enterprisehub.common.exception.BusinessException;
import com.enterprisehub.common.exception.ErrorCode;
import com.enterprisehub.common.web.CurrentUser;
import com.enterprisehub.observability.OperationalMetrics;
import com.enterprisehub.outbox.domain.OutboxEventType;
import com.enterprisehub.outbox.service.OutboxEventService;
import com.enterprisehub.security.user.domain.UserStatus;
import com.enterprisehub.security.user.entity.DepartmentEntity;
import com.enterprisehub.security.user.entity.UserEntity;
import com.enterprisehub.security.user.mapper.DepartmentMapper;
import com.enterprisehub.security.user.mapper.UserMapper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("!local")
public class ApprovalApplicationService {

    private final ApprovalTaskMapper approvalTaskMapper;
    private final ApprovalRecordMapper approvalRecordMapper;
    private final BusinessApplicationMapper applicationMapper;
    private final WorkflowInstanceMapper workflowInstanceMapper;
    private final WorkflowNodeMapper workflowNodeMapper;
    private final DepartmentMapper departmentMapper;
    private final UserMapper userMapper;
    private final BusinessNumberGenerator businessNumberGenerator;
    private final OutboxEventService outboxEventService;
    private final OperationalMetrics operationalMetrics;

    public ApprovalApplicationService(
            ApprovalTaskMapper approvalTaskMapper,
            ApprovalRecordMapper approvalRecordMapper,
            BusinessApplicationMapper applicationMapper,
            WorkflowInstanceMapper workflowInstanceMapper,
            WorkflowNodeMapper workflowNodeMapper,
            DepartmentMapper departmentMapper,
            UserMapper userMapper,
            BusinessNumberGenerator businessNumberGenerator,
            OutboxEventService outboxEventService,
            OperationalMetrics operationalMetrics
    ) {
        this.approvalTaskMapper = approvalTaskMapper;
        this.approvalRecordMapper = approvalRecordMapper;
        this.applicationMapper = applicationMapper;
        this.workflowInstanceMapper = workflowInstanceMapper;
        this.workflowNodeMapper = workflowNodeMapper;
        this.departmentMapper = departmentMapper;
        this.userMapper = userMapper;
        this.businessNumberGenerator = businessNumberGenerator;
        this.outboxEventService = outboxEventService;
        this.operationalMetrics = operationalMetrics;
    }

    public PageResponse<ApprovalTaskVo> todo(int page, int size, CurrentUser currentUser) {
        List<ApprovalTaskEntity> tasks = new ArrayList<>(approvalTaskMapper.selectActiveByAssigneeId(currentUser.id()));
        tasks.addAll(approvalTaskMapper.selectUnclaimedRoleTasks().stream()
                .filter(task -> currentUser.roles().contains(task.getAssigneeRoleCode()))
                .toList());
        tasks = tasks.stream()
                .sorted(Comparator.comparing(ApprovalTaskEntity::getCreatedAt).reversed()
                        .thenComparing(ApprovalTaskEntity::getId, Comparator.reverseOrder()))
                .toList();
        long total = tasks.size();
        int fromIndex = Math.min((page - 1) * size, tasks.size());
        int toIndex = Math.min(fromIndex + size, tasks.size());
        List<ApprovalTaskEntity> pageRecords = tasks.subList(fromIndex, toIndex);
        Map<Long, BusinessApplicationEntity> applications = pageRecords.isEmpty()
                ? Map.of()
                : applicationMapper.selectBatchIds(pageRecords.stream().map(ApprovalTaskEntity::getApplicationId).toList())
                        .stream()
                        .collect(Collectors.toMap(BusinessApplicationEntity::getId, Function.identity()));
        List<ApprovalTaskVo> records = pageRecords.stream()
                .map(task -> toTaskVo(task, applications.get(task.getApplicationId())))
                .toList();
        return PageResponse.of(records, total, page, size);
    }

    public PageResponse<ApprovalRecordVo> history(int page, int size, CurrentUser currentUser) {
        List<ApprovalRecordEntity> records = approvalRecordMapper.selectByOperatorId(currentUser.id());
        int fromIndex = Math.min((page - 1) * size, records.size());
        int toIndex = Math.min(fromIndex + size, records.size());
        return PageResponse.of(
                records.subList(fromIndex, toIndex).stream().map(this::toRecordVo).toList(),
                records.size(),
                page,
                size
        );
    }

    public List<ApprovalRecordVo> historyForApplication(Long applicationId) {
        return approvalRecordMapper.selectByApplicationId(applicationId).stream()
                .map(this::toRecordVo)
                .toList();
    }

    @Transactional
    public ApprovalTaskVo claim(Long taskId, CurrentUser currentUser) {
        ApprovalTaskEntity task = requiredTask(taskId);
        if (task.getStatus() != ApprovalTaskStatus.PENDING
                || task.getAssigneeId() != null
                || task.getAssigneeRoleCode() == null
                || !currentUser.roles().contains(task.getAssigneeRoleCode())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "approval task cannot be claimed by current user");
        }
        LocalDateTime now = LocalDateTime.now();
        task.setAssigneeId(currentUser.id());
        task.setStatus(ApprovalTaskStatus.CLAIMED);
        task.setClaimedAt(now);
        task.setUpdatedAt(now);
        updateTask(task, "approval task was already claimed");
        insertRecord(task, currentUser.id(), ApprovalAction.CLAIM, null, "PENDING", "CLAIMED", now);
        operationalMetrics.approvalAction(ApprovalAction.CLAIM.name());
        return toTaskVo(task, applicationMapper.selectById(task.getApplicationId()));
    }

    @Transactional
    public ApprovalTaskVo approve(Long taskId, ApprovalActionRequest request, CurrentUser currentUser) {
        ApprovalTaskEntity task = requiredTask(taskId);
        ensureCanAct(task, currentUser);
        BusinessApplicationEntity application = requiredProcessingApplication(task.getApplicationId());
        WorkflowInstanceEntity instance = requiredWorkflow(task.getInstanceId());
        LocalDateTime now = LocalDateTime.now();

        task.setStatus(ApprovalTaskStatus.APPROVED);
        task.setCompletedAt(now);
        task.setUpdatedAt(now);
        updateTask(task, "approval task was already completed");
        insertRecord(
                task,
                currentUser.id(),
                ApprovalAction.APPROVE,
                request.comment(),
                application.getStatus().name(),
                ApplicationStatus.APPROVED.name(),
                now
        );

        WorkflowNodeEntity currentNode = workflowNodeMapper.selectById(task.getNodeId());
        if (currentNode == null) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "workflow node not found");
        }
        WorkflowNodeEntity nextNode = findNextEligibleNode(
                workflowNodeMapper.selectByDefinitionId(instance.getDefinitionId()),
                currentNode.getSequenceNo(),
                application
        );
        if (nextNode == null) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "workflow has no end node");
        }
        if (nextNode.getNodeType() == WorkflowNodeType.END) {
            finishApproved(application, instance, nextNode.getNodeCode(), now);
            outboxEventService.record(
                    OutboxEventType.APPLICATION_APPROVED,
                    application.getId(),
                    Map.of(
                            "applicationId", application.getId(),
                            "applicationNo", application.getApplicationNo(),
                            "approverId", currentUser.id()
                    )
            );
        } else {
            instance.setCurrentNodeCode(nextNode.getNodeCode());
            instance.setUpdatedAt(now);
            updateWorkflow(instance);
            application.setCurrentNodeCode(nextNode.getNodeCode());
            application.setUpdatedAt(now);
            updateApplication(application);
            createTask(instance, application, nextNode);
        }
        operationalMetrics.approvalAction(ApprovalAction.APPROVE.name());
        return toTaskVo(task, application);
    }

    @Transactional
    public ApprovalTaskVo reject(Long taskId, ApprovalRejectRequest request, CurrentUser currentUser) {
        ApprovalTaskEntity task = requiredTask(taskId);
        ensureCanAct(task, currentUser);
        BusinessApplicationEntity application = requiredProcessingApplication(task.getApplicationId());
        WorkflowInstanceEntity instance = requiredWorkflow(task.getInstanceId());
        LocalDateTime now = LocalDateTime.now();

        task.setStatus(ApprovalTaskStatus.REJECTED);
        task.setCompletedAt(now);
        task.setUpdatedAt(now);
        updateTask(task, "approval task was already completed");
        application.setStatus(ApplicationStateMachine.reject(application.getStatus()));
        application.setCurrentNodeCode(null);
        application.setUpdatedAt(now);
        updateApplication(application);
        instance.setStatus(WorkflowInstanceStatus.REJECTED);
        instance.setCurrentNodeCode(null);
        instance.setFinishedAt(now);
        instance.setUpdatedAt(now);
        updateWorkflow(instance);
        insertRecord(
                task,
                currentUser.id(),
                ApprovalAction.REJECT,
                request.comment(),
                ApplicationStatus.PROCESSING.name(),
                ApplicationStatus.REJECTED.name(),
                now
        );
        outboxEventService.record(
                OutboxEventType.APPLICATION_REJECTED,
                application.getId(),
                Map.of(
                        "applicationId", application.getId(),
                        "taskId", task.getId(),
                        "operatorId", currentUser.id(),
                        "comment", request.comment() == null ? "" : request.comment()
                )
        );
        operationalMetrics.approvalAction(ApprovalAction.REJECT.name());
        return toTaskVo(task, application);
    }

    void createTask(
            WorkflowInstanceEntity instance,
            BusinessApplicationEntity application,
            WorkflowNodeEntity node
    ) {
        if (node.getNodeType() != WorkflowNodeType.APPROVAL) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        ApprovalTaskEntity task = new ApprovalTaskEntity();
        task.setTaskNo(businessNumberGenerator.nextApprovalTaskNo());
        task.setInstanceId(instance.getId());
        task.setNodeId(node.getId());
        task.setApplicationId(application.getId());
        task.setStatus(ApprovalTaskStatus.PENDING);
        task.setCreatedAt(now);
        task.setUpdatedAt(now);
        task.setVersion(0);
        applyAssignee(task, application, node);
        approvalTaskMapper.insert(task);
    }

    void completeWithoutApproval(BusinessApplicationEntity application, WorkflowInstanceEntity instance) {
        finishApproved(application, instance, instance.getCurrentNodeCode(), LocalDateTime.now());
        outboxEventService.record(
                OutboxEventType.APPLICATION_APPROVED,
                application.getId(),
                Map.of(
                        "applicationId", application.getId(),
                        "applicationNo", application.getApplicationNo(),
                        "approverId", 0L
                )
        );
    }

    void cancelActiveTasksAndWorkflow(BusinessApplicationEntity application, Long operatorId) {
        LocalDateTime now = LocalDateTime.now();
        WorkflowInstanceEntity instance = workflowInstanceMapper.selectByApplicationId(application.getId());
        if (instance != null && instance.getStatus() == WorkflowInstanceStatus.PROCESSING) {
            instance.setStatus(WorkflowInstanceStatus.CANCELLED);
            instance.setCurrentNodeCode(null);
            instance.setFinishedAt(now);
            instance.setUpdatedAt(now);
            updateWorkflow(instance);
        }
        for (ApprovalTaskEntity task : approvalTaskMapper.selectByApplicationId(application.getId())) {
            if (task.getStatus() == ApprovalTaskStatus.PENDING || task.getStatus() == ApprovalTaskStatus.CLAIMED) {
                String beforeStatus = task.getStatus().name();
                task.setStatus(ApprovalTaskStatus.CANCELLED);
                task.setCompletedAt(now);
                task.setUpdatedAt(now);
                updateTask(task, "approval task was modified by another request");
                insertRecord(task, operatorId, ApprovalAction.CANCEL, null, beforeStatus, "CANCELLED", now);
            }
        }
    }

    private void finishApproved(
            BusinessApplicationEntity application,
            WorkflowInstanceEntity instance,
            String endNodeCode,
            LocalDateTime now
    ) {
        application.setStatus(ApplicationStateMachine.approve(application.getStatus()));
        application.setCurrentNodeCode(endNodeCode);
        application.setUpdatedAt(now);
        updateApplication(application);
        instance.setStatus(WorkflowInstanceStatus.COMPLETED);
        instance.setCurrentNodeCode(endNodeCode);
        instance.setFinishedAt(now);
        instance.setUpdatedAt(now);
        updateWorkflow(instance);
    }

    private void applyAssignee(
            ApprovalTaskEntity task,
            BusinessApplicationEntity application,
            WorkflowNodeEntity node
    ) {
        if (node.getAssigneeType() == WorkflowAssigneeType.ROLE) {
            task.setAssigneeRoleCode(node.getAssigneeValue());
            return;
        }
        Long assigneeId;
        if (node.getAssigneeType() == WorkflowAssigneeType.USER) {
            try {
                assigneeId = Long.valueOf(node.getAssigneeValue());
            } catch (NumberFormatException exception) {
                throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "workflow user assignee must be a user id");
            }
        } else if (node.getAssigneeType() == WorkflowAssigneeType.DEPARTMENT_LEADER
                || node.getAssigneeType() == WorkflowAssigneeType.APPLICANT_LEADER) {
            DepartmentEntity department = departmentMapper.selectById(application.getDepartmentId());
            assigneeId = department == null ? null : department.getLeaderId();
        } else {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "unsupported workflow assignee type");
        }
        UserEntity user = assigneeId == null ? null : userMapper.selectByIdActive(assigneeId);
        if (user == null || user.getStatus() != UserStatus.ENABLED) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "workflow assignee is unavailable");
        }
        task.setAssigneeId(assigneeId);
    }

    private void ensureCanAct(ApprovalTaskEntity task, CurrentUser currentUser) {
        if (task.getStatus() == ApprovalTaskStatus.APPROVED
                || task.getStatus() == ApprovalTaskStatus.REJECTED
                || task.getStatus() == ApprovalTaskStatus.CANCELLED) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "approval task already completed");
        }
        if (task.getAssigneeRoleCode() != null) {
            if (task.getStatus() != ApprovalTaskStatus.CLAIMED || !currentUser.id().equals(task.getAssigneeId())) {
                throw new BusinessException(ErrorCode.FORBIDDEN, "role approval task must be claimed before processing");
            }
            return;
        }
        if (!currentUser.id().equals(task.getAssigneeId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "approval task is not assigned to current user");
        }
    }

    private ApprovalTaskEntity requiredTask(Long taskId) {
        ApprovalTaskEntity task = approvalTaskMapper.selectById(taskId);
        if (task == null) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "approval task not found");
        }
        return task;
    }

    private BusinessApplicationEntity requiredProcessingApplication(Long applicationId) {
        BusinessApplicationEntity application = applicationMapper.selectById(applicationId);
        if (application == null) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "application not found");
        }
        if (application.getStatus() != ApplicationStatus.PROCESSING) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "application is not processing");
        }
        return application;
    }

    private WorkflowInstanceEntity requiredWorkflow(Long instanceId) {
        WorkflowInstanceEntity instance = workflowInstanceMapper.selectById(instanceId);
        if (instance == null || instance.getStatus() != WorkflowInstanceStatus.PROCESSING) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "workflow is not processing");
        }
        return instance;
    }

    private WorkflowNodeEntity findNextEligibleNode(
            List<WorkflowNodeEntity> nodes,
            Integer sequenceExclusive,
            BusinessApplicationEntity application
    ) {
        return nodes.stream()
                .filter(node -> node.getSequenceNo() > sequenceExclusive)
                .filter(node -> AmountCondition.matches(node.getConditionExpression(), application.getAmount()))
                .findFirst()
                .orElse(null);
    }

    private void updateTask(ApprovalTaskEntity task, String message) {
        if (approvalTaskMapper.updateById(task) != 1) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, message);
        }
    }

    private void updateApplication(BusinessApplicationEntity application) {
        if (applicationMapper.updateById(application) != 1) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "application was modified by another request");
        }
    }

    private void updateWorkflow(WorkflowInstanceEntity instance) {
        if (workflowInstanceMapper.updateById(instance) != 1) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "workflow was modified by another request");
        }
    }

    private void insertRecord(
            ApprovalTaskEntity task,
            Long operatorId,
            ApprovalAction action,
            String comment,
            String beforeStatus,
            String afterStatus,
            LocalDateTime now
    ) {
        ApprovalRecordEntity record = new ApprovalRecordEntity();
        record.setTaskId(task.getId());
        record.setInstanceId(task.getInstanceId());
        record.setApplicationId(task.getApplicationId());
        record.setOperatorId(operatorId);
        record.setAction(action);
        record.setComment(comment);
        record.setBeforeStatus(beforeStatus);
        record.setAfterStatus(afterStatus);
        record.setCreatedAt(now);
        approvalRecordMapper.insert(record);
    }

    private ApprovalTaskVo toTaskVo(ApprovalTaskEntity task, BusinessApplicationEntity application) {
        return new ApprovalTaskVo(
                task.getId(),
                task.getTaskNo(),
                task.getApplicationId(),
                application == null ? null : application.getApplicationNo(),
                application == null ? null : application.getTitle(),
                application == null ? null : application.getType(),
                task.getNodeId(),
                task.getAssigneeId(),
                task.getAssigneeRoleCode(),
                task.getStatus(),
                task.getClaimedAt(),
                task.getCompletedAt(),
                task.getDueAt(),
                task.getCreatedAt()
        );
    }

    private ApprovalRecordVo toRecordVo(ApprovalRecordEntity record) {
        return new ApprovalRecordVo(
                record.getId(),
                record.getTaskId(),
                record.getOperatorId(),
                record.getAction(),
                record.getComment(),
                record.getBeforeStatus(),
                record.getAfterStatus(),
                record.getCreatedAt()
        );
    }
}
