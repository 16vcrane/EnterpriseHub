package com.enterprisehub.audit.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.enterprisehub.audit.entity.AuditLogEntity;
import com.enterprisehub.audit.mapper.AuditLogMapper;
import com.enterprisehub.audit.vo.AuditLogVo;
import com.enterprisehub.common.api.PageResponse;
import com.enterprisehub.common.web.CurrentUser;
import com.enterprisehub.security.user.domain.DataScope;
import com.enterprisehub.security.user.mapper.DepartmentMapper;
import com.enterprisehub.security.user.mapper.UserMapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("!local")
public class AuditLogApplicationService {

    private final AuditLogMapper auditLogMapper;
    private final DepartmentMapper departmentMapper;
    private final UserMapper userMapper;
    private final AuditDetailSanitizer detailSanitizer;

    public AuditLogApplicationService(
            AuditLogMapper auditLogMapper,
            DepartmentMapper departmentMapper,
            UserMapper userMapper,
            AuditDetailSanitizer detailSanitizer
    ) {
        this.auditLogMapper = auditLogMapper;
        this.departmentMapper = departmentMapper;
        this.userMapper = userMapper;
        this.detailSanitizer = detailSanitizer;
    }

    public PageResponse<AuditLogVo> page(
            int page,
            int size,
            Long userId,
            String module,
            String resourceType,
            LocalDateTime startedAt,
            LocalDateTime endedAt,
            CurrentUser currentUser
    ) {
        LambdaQueryWrapper<AuditLogEntity> query = new LambdaQueryWrapper<AuditLogEntity>()
                .eq(userId != null, AuditLogEntity::getUserId, userId)
                .eq(module != null && !module.isBlank(), AuditLogEntity::getModule, module)
                .eq(resourceType != null && !resourceType.isBlank(), AuditLogEntity::getResourceType, resourceType)
                .ge(startedAt != null, AuditLogEntity::getCreatedAt, startedAt)
                .le(endedAt != null, AuditLogEntity::getCreatedAt, endedAt)
                .orderByDesc(AuditLogEntity::getCreatedAt)
                .orderByDesc(AuditLogEntity::getId);
        applyDataScope(query, currentUser);
        Page<AuditLogEntity> result = auditLogMapper.selectPage(new Page<>(page, size), query);
        return PageResponse.of(result.getRecords().stream().map(this::toVo).toList(), result.getTotal(), page, size);
    }

    public void recordHttp(
            CurrentUser currentUser,
            String traceId,
            String operation,
            String module,
            String resourceType,
            String resourceId,
            String requestMethod,
            String requestUri,
            String requestIp,
            int status
    ) {
        insert(
                null,
                traceId,
                currentUser == null ? null : currentUser.id(),
                currentUser == null ? null : currentUser.username(),
                operation,
                module,
                resourceType,
                resourceId,
                requestMethod,
                requestUri,
                requestIp,
                status < 400 ? "SUCCESS" : "FAILURE",
                status < 400 ? null : "HTTP_" + status,
                Map.of("status", status)
        );
    }

    public void recordEvent(
            String eventId,
            String traceId,
            String operation,
            String module,
            String resourceType,
            String resourceId,
            Long userId,
            Map<String, ?> detail
    ) {
        insert(eventId, traceId, userId, null, operation, module, resourceType, resourceId,
                null, null, null, "SUCCESS", null, detail);
    }

    private void insert(
            String eventId,
            String traceId,
            Long userId,
            String username,
            String operation,
            String module,
            String resourceType,
            String resourceId,
            String requestMethod,
            String requestUri,
            String requestIp,
            String result,
            String errorCode,
            Map<String, ?> detail
    ) {
        AuditLogEntity entity = new AuditLogEntity();
        entity.setEventId(eventId);
        entity.setTraceId(traceId);
        entity.setUserId(userId);
        entity.setUsername(username);
        entity.setOperation(operation);
        entity.setModule(module);
        entity.setResourceType(resourceType);
        entity.setResourceId(resourceId);
        entity.setRequestMethod(requestMethod);
        entity.setRequestUri(requestUri);
        entity.setRequestIp(requestIp);
        entity.setResult(result);
        entity.setErrorCode(errorCode);
        entity.setDetailJson(detail == null || detail.isEmpty() ? null : detailSanitizer.sanitize(detail));
        entity.setCreatedAt(LocalDateTime.now());
        auditLogMapper.insert(entity);
    }

    private void applyDataScope(LambdaQueryWrapper<AuditLogEntity> query, CurrentUser currentUser) {
        if (currentUser.dataScope() == DataScope.ALL) {
            return;
        }
        if (currentUser.dataScope() == DataScope.SELF) {
            query.eq(AuditLogEntity::getUserId, currentUser.id());
            return;
        }
        List<Long> userIds = userMapper.selectIdsByDepartmentIds(
                departmentMapper.selectDescendantIds(currentUser.departmentId())
        );
        if (userIds.isEmpty()) {
            query.eq(AuditLogEntity::getUserId, -1L);
            return;
        }
        query.in(AuditLogEntity::getUserId, userIds);
    }

    private AuditLogVo toVo(AuditLogEntity entity) {
        return new AuditLogVo(
                entity.getId(),
                entity.getTraceId(),
                entity.getEventId(),
                entity.getUserId(),
                entity.getUsername(),
                entity.getOperation(),
                entity.getModule(),
                entity.getResourceType(),
                entity.getResourceId(),
                entity.getRequestMethod(),
                entity.getRequestUri(),
                entity.getRequestIp(),
                entity.getResult(),
                entity.getErrorCode(),
                detailSanitizer.parse(entity.getDetailJson()),
                entity.getCreatedAt()
        );
    }
}
