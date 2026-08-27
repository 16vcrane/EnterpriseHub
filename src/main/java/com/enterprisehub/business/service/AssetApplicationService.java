package com.enterprisehub.business.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.enterprisehub.application.entity.BusinessApplicationEntity;
import com.enterprisehub.application.service.BusinessNumberGenerator;
import com.enterprisehub.business.domain.AssetAction;
import com.enterprisehub.business.domain.AssetStateMachine;
import com.enterprisehub.business.domain.AssetStatus;
import com.enterprisehub.business.dto.AssetAssignRequest;
import com.enterprisehub.business.dto.AssetCreateRequest;
import com.enterprisehub.business.dto.AssetReturnRequest;
import com.enterprisehub.business.dto.AssetScrapRequest;
import com.enterprisehub.business.dto.AssetTransferRequest;
import com.enterprisehub.business.entity.AssetEntity;
import com.enterprisehub.business.entity.AssetRecordEntity;
import com.enterprisehub.business.entity.AssetRequestEntity;
import com.enterprisehub.business.mapper.AssetMapper;
import com.enterprisehub.business.mapper.AssetRecordMapper;
import com.enterprisehub.business.mapper.AssetRequestMapper;
import com.enterprisehub.business.vo.AssetDetailVo;
import com.enterprisehub.business.vo.AssetRecordVo;
import com.enterprisehub.business.vo.AssetVo;
import com.enterprisehub.common.api.PageResponse;
import com.enterprisehub.common.exception.BusinessException;
import com.enterprisehub.common.exception.ErrorCode;
import com.enterprisehub.common.web.CurrentUser;
import com.enterprisehub.outbox.domain.OutboxEventType;
import com.enterprisehub.outbox.service.OutboxEventService;
import com.enterprisehub.security.user.domain.DataScope;
import com.enterprisehub.security.user.domain.UserStatus;
import com.enterprisehub.security.user.entity.DepartmentEntity;
import com.enterprisehub.security.user.entity.UserEntity;
import com.enterprisehub.security.user.mapper.DepartmentMapper;
import com.enterprisehub.security.user.mapper.UserMapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("!local")
public class AssetApplicationService {

    private final AssetMapper assetMapper;
    private final AssetRequestMapper assetRequestMapper;
    private final AssetRecordMapper assetRecordMapper;
    private final DepartmentMapper departmentMapper;
    private final UserMapper userMapper;
    private final BusinessApplicationApprovalChecker approvalChecker;
    private final BusinessNumberGenerator numberGenerator;
    private final OutboxEventService outboxEventService;

    public AssetApplicationService(
            AssetMapper assetMapper,
            AssetRequestMapper assetRequestMapper,
            AssetRecordMapper assetRecordMapper,
            DepartmentMapper departmentMapper,
            UserMapper userMapper,
            BusinessApplicationApprovalChecker approvalChecker,
            BusinessNumberGenerator numberGenerator,
            OutboxEventService outboxEventService
    ) {
        this.assetMapper = assetMapper;
        this.assetRequestMapper = assetRequestMapper;
        this.assetRecordMapper = assetRecordMapper;
        this.departmentMapper = departmentMapper;
        this.userMapper = userMapper;
        this.approvalChecker = approvalChecker;
        this.numberGenerator = numberGenerator;
        this.outboxEventService = outboxEventService;
    }

    public PageResponse<AssetVo> page(
            int page,
            int size,
            AssetStatus status,
            String categoryCode,
            CurrentUser currentUser
    ) {
        Page<AssetEntity> result = new Page<>(page, size);
        LambdaQueryWrapper<AssetEntity> query = new LambdaQueryWrapper<AssetEntity>()
                .eq(status != null, AssetEntity::getStatus, status)
                .eq(categoryCode != null && !categoryCode.isBlank(), AssetEntity::getCategoryCode, categoryCode)
                .orderByDesc(AssetEntity::getCreatedAt)
                .orderByDesc(AssetEntity::getId);
        applyDataScope(query, currentUser);
        Page<AssetEntity> records = assetMapper.selectPage(result, query);
        return PageResponse.of(records.getRecords().stream().map(this::toVo).toList(), records.getTotal(), page, size);
    }

    public AssetDetailVo get(Long id, CurrentUser currentUser) {
        AssetEntity asset = requiredAccessible(id, currentUser);
        List<AssetRecordVo> records = assetRecordMapper.selectByAssetId(id).stream()
                .map(this::toRecordVo)
                .toList();
        return new AssetDetailVo(toVo(asset), records);
    }

    @Transactional
    public AssetVo create(AssetCreateRequest request, CurrentUser currentUser) {
        Long departmentId = request.departmentId() == null ? currentUser.departmentId() : request.departmentId();
        ensureDepartmentAccessible(departmentId, currentUser);
        LocalDateTime now = LocalDateTime.now();
        AssetEntity asset = new AssetEntity();
        asset.setAssetNo(numberGenerator.nextAssetNo());
        asset.setAssetName(request.assetName());
        asset.setCategoryCode(request.categoryCode());
        asset.setSerialNo(request.serialNo());
        asset.setPurchaseAmount(request.purchaseAmount());
        asset.setPurchaseDate(request.purchaseDate());
        asset.setLocation(request.location());
        asset.setStatus(AssetStatus.AVAILABLE);
        asset.setDepartmentId(departmentId);
        asset.setCreatedAt(now);
        asset.setUpdatedAt(now);
        asset.setDeleted(0);
        asset.setVersion(0);
        try {
            assetMapper.insert(asset);
        } catch (DuplicateKeyException exception) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "asset serial number already exists");
        }
        return toVo(asset);
    }

    @Transactional
    public AssetVo assign(Long id, AssetAssignRequest request, CurrentUser currentUser) {
        AssetEntity asset = requiredAccessible(id, currentUser);
        UserEntity targetUser = requiredEnabledUser(request.toUserId());
        BusinessApplicationEntity application = approvalChecker.requireApproved(request.applicationId());
        if (!targetUser.getId().equals(application.getApplicantId())) {
            throw new BusinessException(
                    ErrorCode.BUSINESS_CONFLICT,
                    "asset request applicant must match asset assignee"
            );
        }
        AssetStateMachine.assign(asset.getStatus());
        createAssetRequest(asset, request);

        Long fromUserId = asset.getCustodianId();
        Long fromDepartmentId = asset.getDepartmentId();
        LocalDateTime now = LocalDateTime.now();
        asset.setStatus(AssetStatus.IN_USE);
        asset.setCustodianId(targetUser.getId());
        asset.setDepartmentId(targetUser.getDepartmentId());
        asset.setUpdatedAt(now);
        updateAsset(asset);
        insertRecord(
                asset,
                currentUser.id(),
                fromUserId,
                targetUser.getId(),
                fromDepartmentId,
                targetUser.getDepartmentId(),
                AssetAction.ASSIGN,
                request.reason(),
                now
        );
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("assetId", asset.getId());
        payload.put("assetNo", asset.getAssetNo());
        payload.put("fromUserId", fromUserId);
        payload.put("toUserId", targetUser.getId());
        outboxEventService.record(OutboxEventType.ASSET_ASSIGNED, asset.getId(), payload);
        return toVo(asset);
    }

    @Transactional
    public AssetVo returnAsset(Long id, AssetReturnRequest request, CurrentUser currentUser) {
        AssetEntity asset = requiredAccessible(id, currentUser);
        AssetStateMachine.returnToAvailable(asset.getStatus());
        Long fromUserId = asset.getCustodianId();
        Long fromDepartmentId = asset.getDepartmentId();
        LocalDateTime now = LocalDateTime.now();
        asset.setStatus(AssetStatus.AVAILABLE);
        asset.setCustodianId(null);
        asset.setUpdatedAt(now);
        updateAsset(asset);
        insertRecord(
                asset,
                currentUser.id(),
                fromUserId,
                null,
                fromDepartmentId,
                asset.getDepartmentId(),
                AssetAction.RETURN,
                request.remark(),
                now
        );
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("assetId", asset.getId());
        payload.put("assetNo", asset.getAssetNo());
        payload.put("userId", fromUserId == null ? currentUser.id() : fromUserId);
        outboxEventService.record(OutboxEventType.ASSET_RETURNED, asset.getId(), payload);
        return toVo(asset);
    }

    @Transactional
    public AssetVo transfer(Long id, AssetTransferRequest request, CurrentUser currentUser) {
        AssetEntity asset = requiredAccessible(id, currentUser);
        UserEntity targetUser = requiredEnabledUser(request.toUserId());
        AssetStateMachine.transfer(asset.getStatus());
        Long fromUserId = asset.getCustodianId();
        Long fromDepartmentId = asset.getDepartmentId();
        LocalDateTime now = LocalDateTime.now();
        asset.setStatus(AssetStatus.IN_USE);
        asset.setCustodianId(targetUser.getId());
        asset.setDepartmentId(targetUser.getDepartmentId());
        asset.setUpdatedAt(now);
        updateAsset(asset);
        insertRecord(
                asset,
                currentUser.id(),
                fromUserId,
                targetUser.getId(),
                fromDepartmentId,
                targetUser.getDepartmentId(),
                AssetAction.TRANSFER,
                request.remark(),
                now
        );
        return toVo(asset);
    }

    @Transactional
    public AssetVo scrap(Long id, AssetScrapRequest request, CurrentUser currentUser) {
        AssetEntity asset = requiredAccessible(id, currentUser);
        AssetStateMachine.scrap(asset.getStatus());
        LocalDateTime now = LocalDateTime.now();
        Long fromUserId = asset.getCustodianId();
        Long fromDepartmentId = asset.getDepartmentId();
        asset.setStatus(AssetStatus.SCRAPPED);
        asset.setCustodianId(null);
        asset.setUpdatedAt(now);
        updateAsset(asset);
        insertRecord(
                asset,
                currentUser.id(),
                fromUserId,
                null,
                fromDepartmentId,
                asset.getDepartmentId(),
                AssetAction.SCRAP,
                request.remark(),
                now
        );
        return toVo(asset);
    }

    private void createAssetRequest(AssetEntity asset, AssetAssignRequest request) {
        AssetRequestEntity existing = assetRequestMapper.selectOne(
                new LambdaQueryWrapper<AssetRequestEntity>()
                        .eq(AssetRequestEntity::getApplicationId, request.applicationId())
        );
        if (existing != null) {
            if (!asset.getId().equals(existing.getAssetId())) {
                throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "application is already linked to another asset");
            }
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        AssetRequestEntity entity = new AssetRequestEntity();
        entity.setApplicationId(request.applicationId());
        entity.setAssetId(asset.getId());
        entity.setRequestType("ASSIGN");
        entity.setQuantity(1);
        entity.setExpectedReturnDate(request.expectedReturnDate());
        entity.setReason(request.reason());
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        assetRequestMapper.insert(entity);
    }

    private AssetEntity requiredAccessible(Long id, CurrentUser currentUser) {
        AssetEntity asset = assetMapper.selectById(id);
        if (asset == null || !canAccess(asset, currentUser)) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "asset not found");
        }
        return asset;
    }

    private UserEntity requiredEnabledUser(Long userId) {
        UserEntity user = userMapper.selectByIdActive(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "user not found");
        }
        if (user.getStatus() != UserStatus.ENABLED) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "user is disabled");
        }
        return user;
    }

    private void ensureDepartmentAccessible(Long departmentId, CurrentUser currentUser) {
        DepartmentEntity department = departmentMapper.selectById(departmentId);
        if (department == null) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "department not found");
        }
        if (currentUser.dataScope() == DataScope.SELF && !departmentId.equals(currentUser.departmentId())
                || currentUser.dataScope() == DataScope.DEPARTMENT
                && !departmentMapper.selectDescendantIds(currentUser.departmentId()).contains(departmentId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "department is outside current data scope");
        }
    }

    private void applyDataScope(LambdaQueryWrapper<AssetEntity> query, CurrentUser currentUser) {
        if (currentUser.dataScope() == DataScope.ALL) {
            return;
        }
        if (currentUser.dataScope() == DataScope.SELF) {
            query.eq(AssetEntity::getCustodianId, currentUser.id());
            return;
        }
        query.in(AssetEntity::getDepartmentId, departmentMapper.selectDescendantIds(currentUser.departmentId()));
    }

    private boolean canAccess(AssetEntity asset, CurrentUser currentUser) {
        if (currentUser.dataScope() == DataScope.ALL) {
            return true;
        }
        if (currentUser.dataScope() == DataScope.SELF) {
            return currentUser.id().equals(asset.getCustodianId());
        }
        return asset.getDepartmentId() != null
                && departmentMapper.selectDescendantIds(currentUser.departmentId()).contains(asset.getDepartmentId());
    }

    private void updateAsset(AssetEntity asset) {
        if (assetMapper.updateById(asset) != 1) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "asset was modified by another request");
        }
    }

    private void insertRecord(
            AssetEntity asset,
            Long operatorId,
            Long fromUserId,
            Long toUserId,
            Long fromDepartmentId,
            Long toDepartmentId,
            AssetAction action,
            String remark,
            LocalDateTime now
    ) {
        AssetRecordEntity record = new AssetRecordEntity();
        record.setAssetId(asset.getId());
        record.setOperatorId(operatorId);
        record.setFromUserId(fromUserId);
        record.setToUserId(toUserId);
        record.setFromDepartmentId(fromDepartmentId);
        record.setToDepartmentId(toDepartmentId);
        record.setAction(action);
        record.setRemark(remark);
        record.setCreatedAt(now);
        assetRecordMapper.insert(record);
    }

    private AssetVo toVo(AssetEntity asset) {
        return new AssetVo(
                asset.getId(),
                asset.getAssetNo(),
                asset.getAssetName(),
                asset.getCategoryCode(),
                asset.getSerialNo(),
                asset.getPurchaseAmount(),
                asset.getPurchaseDate(),
                asset.getLocation(),
                asset.getStatus(),
                asset.getCustodianId(),
                asset.getDepartmentId(),
                asset.getCreatedAt(),
                asset.getUpdatedAt(),
                asset.getVersion()
        );
    }

    private AssetRecordVo toRecordVo(AssetRecordEntity record) {
        return new AssetRecordVo(
                record.getId(),
                record.getOperatorId(),
                record.getFromUserId(),
                record.getToUserId(),
                record.getFromDepartmentId(),
                record.getToDepartmentId(),
                record.getAction(),
                record.getRemark(),
                record.getCreatedAt()
        );
    }
}
