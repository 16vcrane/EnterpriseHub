package com.enterprisehub.business.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.enterprisehub.business.domain.ContractStateMachine;
import com.enterprisehub.business.domain.ContractStatus;
import com.enterprisehub.business.dto.ContractCreateRequest;
import com.enterprisehub.business.dto.ContractStatusRequest;
import com.enterprisehub.business.dto.ContractUpdateRequest;
import com.enterprisehub.business.entity.ContractEntity;
import com.enterprisehub.business.mapper.ContractMapper;
import com.enterprisehub.business.vo.ContractVo;
import com.enterprisehub.application.service.BusinessNumberGenerator;
import com.enterprisehub.common.api.PageResponse;
import com.enterprisehub.common.exception.BusinessException;
import com.enterprisehub.common.exception.ErrorCode;
import com.enterprisehub.common.web.CurrentUser;
import com.enterprisehub.outbox.domain.OutboxEventType;
import com.enterprisehub.outbox.service.OutboxEventService;
import com.enterprisehub.security.user.domain.DataScope;
import com.enterprisehub.security.user.mapper.DepartmentMapper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("!local")
public class ContractApplicationService {

    private final ContractMapper contractMapper;
    private final DepartmentMapper departmentMapper;
    private final BusinessApplicationApprovalChecker approvalChecker;
    private final BusinessNumberGenerator numberGenerator;
    private final OutboxEventService outboxEventService;

    public ContractApplicationService(
            ContractMapper contractMapper,
            DepartmentMapper departmentMapper,
            BusinessApplicationApprovalChecker approvalChecker,
            BusinessNumberGenerator numberGenerator,
            OutboxEventService outboxEventService
    ) {
        this.contractMapper = contractMapper;
        this.departmentMapper = departmentMapper;
        this.approvalChecker = approvalChecker;
        this.numberGenerator = numberGenerator;
        this.outboxEventService = outboxEventService;
    }

    public PageResponse<ContractVo> page(
            int page,
            int size,
            ContractStatus status,
            String contractType,
            CurrentUser currentUser
    ) {
        Page<ContractEntity> result = new Page<>(page, size);
        LambdaQueryWrapper<ContractEntity> query = new LambdaQueryWrapper<ContractEntity>()
                .eq(status != null, ContractEntity::getStatus, status)
                .eq(contractType != null && !contractType.isBlank(), ContractEntity::getContractType, contractType)
                .orderByDesc(ContractEntity::getCreatedAt)
                .orderByDesc(ContractEntity::getId);
        applyDataScope(query, currentUser);
        Page<ContractEntity> records = contractMapper.selectPage(result, query);
        return PageResponse.of(records.getRecords().stream().map(this::toVo).toList(), records.getTotal(), page, size);
    }

    public ContractVo get(Long id, CurrentUser currentUser) {
        return toVo(requiredAccessible(id, currentUser));
    }

    @Transactional
    public ContractVo create(ContractCreateRequest request, CurrentUser currentUser) {
        validateDates(request.startDate(), request.endDate());
        if (request.applicationId() != null) {
            approvalChecker.required(request.applicationId());
        }
        LocalDateTime now = LocalDateTime.now();
        ContractEntity entity = new ContractEntity();
        entity.setContractNo(numberGenerator.nextContractNo());
        apply(entity, request);
        entity.setOwnerId(currentUser.id());
        entity.setDepartmentId(currentUser.departmentId());
        entity.setStatus(ContractStatus.DRAFT);
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        entity.setDeleted(0);
        entity.setVersion(0);
        contractMapper.insert(entity);
        return toVo(entity);
    }

    @Transactional
    public ContractVo update(Long id, ContractUpdateRequest request, CurrentUser currentUser) {
        validateDates(request.startDate(), request.endDate());
        ContractEntity entity = requiredAccessible(id, currentUser);
        requireOwner(entity, currentUser);
        ContractStateMachine.requireEditable(entity.getStatus());
        if (request.applicationId() != null) {
            approvalChecker.required(request.applicationId());
        }
        apply(entity, request);
        entity.setUpdatedAt(LocalDateTime.now());
        update(entity);
        return toVo(entity);
    }

    @Transactional
    public ContractVo changeStatus(Long id, ContractStatusRequest request, CurrentUser currentUser) {
        ContractEntity entity = requiredAccessible(id, currentUser);
        requireOwner(entity, currentUser);
        if (request.status() == ContractStatus.ACTIVE) {
            if (entity.getApplicationId() == null) {
                throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "contract activation requires an application");
            }
            approvalChecker.requireApproved(entity.getApplicationId());
            entity.setStatus(ContractStateMachine.activate(entity.getStatus()));
        } else if (request.status() == ContractStatus.TERMINATED) {
            entity.setStatus(ContractStateMachine.terminate(entity.getStatus()));
        } else {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "only ACTIVE and TERMINATED are supported");
        }
        entity.setUpdatedAt(LocalDateTime.now());
        update(entity);
        return toVo(entity);
    }

    public List<ContractVo> expiring(CurrentUser currentUser) {
        LambdaQueryWrapper<ContractEntity> query = new LambdaQueryWrapper<ContractEntity>()
                .in(ContractEntity::getStatus, ContractStatus.ACTIVE, ContractStatus.EXPIRING)
                .between(ContractEntity::getEndDate, LocalDate.now(), LocalDate.now().plusDays(30))
                .orderByAsc(ContractEntity::getEndDate)
                .orderByAsc(ContractEntity::getId);
        applyDataScope(query, currentUser);
        return contractMapper.selectList(query).stream().map(this::toVo).toList();
    }

    @Transactional
    public int markExpiringContracts() {
        List<ContractEntity> contracts = contractMapper.selectList(new LambdaQueryWrapper<ContractEntity>()
                .eq(ContractEntity::getStatus, ContractStatus.ACTIVE)
                .between(ContractEntity::getEndDate, LocalDate.now(), LocalDate.now().plusDays(30))
                .orderByAsc(ContractEntity::getEndDate)
                .orderByAsc(ContractEntity::getId));
        LocalDateTime now = LocalDateTime.now();
        for (ContractEntity contract : contracts) {
            contract.setStatus(ContractStatus.EXPIRING);
            contract.setUpdatedAt(now);
            update(contract);
            outboxEventService.record(
                    OutboxEventType.CONTRACT_EXPIRING,
                    contract.getId(),
                    Map.of(
                            "contractId", contract.getId(),
                            "contractNo", contract.getContractNo(),
                            "endDate", contract.getEndDate().toString(),
                            "ownerId", contract.getOwnerId()
                    )
            );
        }
        return contracts.size();
    }

    private ContractEntity requiredAccessible(Long id, CurrentUser currentUser) {
        ContractEntity entity = contractMapper.selectById(id);
        if (entity == null || !canAccess(entity, currentUser)) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "contract not found");
        }
        return entity;
    }

    private void requireOwner(ContractEntity entity, CurrentUser currentUser) {
        if (!entity.getOwnerId().equals(currentUser.id())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "only the contract owner can modify this contract");
        }
    }

    private void applyDataScope(LambdaQueryWrapper<ContractEntity> query, CurrentUser currentUser) {
        if (currentUser.dataScope() == DataScope.ALL) {
            return;
        }
        if (currentUser.dataScope() == DataScope.SELF) {
            query.eq(ContractEntity::getOwnerId, currentUser.id());
            return;
        }
        query.in(ContractEntity::getDepartmentId, departmentMapper.selectDescendantIds(currentUser.departmentId()));
    }

    private boolean canAccess(ContractEntity entity, CurrentUser currentUser) {
        return currentUser.dataScope() == DataScope.ALL
                || currentUser.dataScope() == DataScope.SELF && currentUser.id().equals(entity.getOwnerId())
                || currentUser.dataScope() == DataScope.DEPARTMENT
                && departmentMapper.selectDescendantIds(currentUser.departmentId()).contains(entity.getDepartmentId());
    }

    private void validateDates(LocalDate startDate, LocalDate endDate) {
        if (endDate.isBefore(startDate)) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "contract end date must not be before start date");
        }
    }

    private void apply(ContractEntity entity, ContractCreateRequest request) {
        entity.setName(request.name());
        entity.setContractType(request.contractType());
        entity.setPartyA(request.partyA());
        entity.setPartyB(request.partyB());
        entity.setAmount(request.amount());
        entity.setCurrency(request.currency() == null || request.currency().isBlank() ? "CNY" : request.currency());
        entity.setStartDate(request.startDate());
        entity.setEndDate(request.endDate());
        entity.setApplicationId(request.applicationId());
        entity.setContentSummary(request.contentSummary());
    }

    private void apply(ContractEntity entity, ContractUpdateRequest request) {
        entity.setName(request.name());
        entity.setContractType(request.contractType());
        entity.setPartyA(request.partyA());
        entity.setPartyB(request.partyB());
        entity.setAmount(request.amount());
        entity.setCurrency(request.currency() == null || request.currency().isBlank() ? "CNY" : request.currency());
        entity.setStartDate(request.startDate());
        entity.setEndDate(request.endDate());
        entity.setApplicationId(request.applicationId());
        entity.setContentSummary(request.contentSummary());
    }

    private void update(ContractEntity entity) {
        if (contractMapper.updateById(entity) != 1) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "contract was modified by another request");
        }
    }

    private ContractVo toVo(ContractEntity entity) {
        return new ContractVo(
                entity.getId(),
                entity.getContractNo(),
                entity.getName(),
                entity.getContractType(),
                entity.getPartyA(),
                entity.getPartyB(),
                entity.getAmount(),
                entity.getCurrency(),
                entity.getStartDate(),
                entity.getEndDate(),
                entity.getStatus(),
                entity.getOwnerId(),
                entity.getDepartmentId(),
                entity.getApplicationId(),
                entity.getContentSummary(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getVersion()
        );
    }
}
