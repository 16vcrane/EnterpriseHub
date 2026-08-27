package com.enterprisehub.export.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.enterprisehub.common.api.PageResponse;
import com.enterprisehub.common.exception.BusinessException;
import com.enterprisehub.common.exception.ErrorCode;
import com.enterprisehub.common.web.CurrentUser;
import com.enterprisehub.export.domain.ExportType;
import com.enterprisehub.export.dto.ExportCreateRequest;
import com.enterprisehub.export.entity.ExportTaskEntity;
import com.enterprisehub.export.mapper.ExportTaskMapper;
import com.enterprisehub.export.vo.ExportDownloadVo;
import com.enterprisehub.export.vo.ExportTaskVo;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("!local")
public class ExportTaskApplicationService {

    private final ExportTaskMapper exportTaskMapper;
    private final ExportTaskRunner exportTaskRunner;
    private final ExportObjectStorageService objectStorageService;

    public ExportTaskApplicationService(
            ExportTaskMapper exportTaskMapper,
            ExportTaskRunner exportTaskRunner,
            ExportObjectStorageService objectStorageService
    ) {
        this.exportTaskMapper = exportTaskMapper;
        this.exportTaskRunner = exportTaskRunner;
        this.objectStorageService = objectStorageService;
    }

    @Transactional
    public ExportTaskVo create(ExportCreateRequest request, CurrentUser currentUser) {
        requirePermission(request.exportType(), currentUser);
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        ExportTaskEntity task = new ExportTaskEntity();
        task.setTaskNo("EXP-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase());
        task.setRequesterId(currentUser.id());
        task.setExportType(request.exportType());
        task.setStatus(com.enterprisehub.export.domain.ExportTaskStatus.NEW);
        task.setCreatedAt(now);
        task.setUpdatedAt(now);
        task.setDeleted(0);
        task.setVersion(0);
        exportTaskMapper.insert(task);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                exportTaskRunner.run(task.getId(), currentUser);
            }
        });
        return toVo(task);
    }

    public PageResponse<ExportTaskVo> page(int page, int size, CurrentUser currentUser) {
        Page<ExportTaskEntity> result = exportTaskMapper.selectPage(
                new Page<>(page, size),
                new LambdaQueryWrapper<ExportTaskEntity>()
                        .eq(ExportTaskEntity::getRequesterId, currentUser.id())
                        .orderByDesc(ExportTaskEntity::getCreatedAt)
                        .orderByDesc(ExportTaskEntity::getId)
        );
        return PageResponse.of(result.getRecords().stream().map(this::toVo).toList(), result.getTotal(), page, size);
    }

    public ExportDownloadVo download(Long id, CurrentUser currentUser) {
        ExportTaskEntity task = requiredTask(id, currentUser);
        if (task.getStatus() != com.enterprisehub.export.domain.ExportTaskStatus.SUCCEEDED || task.getObjectKey() == null) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "export file is not ready");
        }
        return new ExportDownloadVo(task.getFileName(), objectStorageService.downloadUrl(task.getObjectKey()));
    }

    private ExportTaskEntity requiredTask(Long id, CurrentUser currentUser) {
        ExportTaskEntity task = exportTaskMapper.selectById(id);
        if (task == null || !currentUser.id().equals(task.getRequesterId())) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "export task not found");
        }
        return task;
    }

    private void requirePermission(ExportType exportType, CurrentUser currentUser) {
        String requiredPermission = switch (exportType) {
            case APPLICATIONS -> "application:read";
            case AUDIT_LOGS -> "audit:read";
        };
        if (!currentUser.permissions().contains(requiredPermission)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "current user cannot export " + exportType);
        }
    }

    private ExportTaskVo toVo(ExportTaskEntity task) {
        return new ExportTaskVo(
                task.getId(),
                task.getTaskNo(),
                task.getExportType(),
                task.getStatus(),
                task.getFileName(),
                task.getErrorMessage(),
                task.getCompletedAt(),
                task.getCreatedAt()
        );
    }
}
