package com.enterprisehub.security.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.enterprisehub.common.api.PageResponse;
import com.enterprisehub.common.exception.BusinessException;
import com.enterprisehub.common.exception.ErrorCode;
import com.enterprisehub.common.web.CurrentUser;
import com.enterprisehub.security.user.domain.DataScope;
import com.enterprisehub.security.user.domain.UserStatus;
import com.enterprisehub.security.user.dto.UserCreateRequest;
import com.enterprisehub.security.user.dto.UserUpdateRequest;
import com.enterprisehub.security.user.entity.DepartmentEntity;
import com.enterprisehub.security.user.entity.UserEntity;
import com.enterprisehub.security.user.mapper.DepartmentMapper;
import com.enterprisehub.security.user.mapper.UserMapper;
import com.enterprisehub.security.user.vo.UserVo;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("!local")
public class UserApplicationService {

    private final UserMapper userMapper;
    private final DepartmentMapper departmentMapper;
    private final PasswordEncoder passwordEncoder;
    private final PermissionCacheService permissionCacheService;

    public UserApplicationService(
            UserMapper userMapper,
            DepartmentMapper departmentMapper,
            PasswordEncoder passwordEncoder,
            PermissionCacheService permissionCacheService
    ) {
        this.userMapper = userMapper;
        this.departmentMapper = departmentMapper;
        this.passwordEncoder = passwordEncoder;
        this.permissionCacheService = permissionCacheService;
    }

    public PageResponse<UserVo> page(int page, int size, String keyword, CurrentUser currentUser) {
        Page<UserEntity> result = new Page<>(page, size);
        boolean hasKeyword = keyword != null && !keyword.isBlank();
        LambdaQueryWrapper<UserEntity> query = new LambdaQueryWrapper<UserEntity>()
                .and(hasKeyword, wrapper -> wrapper
                        .like(UserEntity::getUsername, keyword)
                        .or()
                        .like(UserEntity::getRealName, keyword))
                .orderByDesc(UserEntity::getCreatedAt)
                .orderByDesc(UserEntity::getId);
        applyDataScope(query, currentUser);
        Page<UserEntity> records = userMapper.selectPage(result, query);
        return PageResponse.of(records.getRecords().stream().map(this::toVo).toList(),
                records.getTotal(), page, size);
    }

    public UserVo get(Long id, CurrentUser currentUser) {
        UserEntity entity = userMapper.selectByIdActive(id);
        if (entity == null || !canAccess(entity, currentUser)) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "user not found");
        }
        return toVo(entity);
    }

    @Transactional
    public UserVo create(UserCreateRequest request) {
        ensureDepartment(request.departmentId());
        UserEntity entity = new UserEntity();
        entity.setUsername(request.username());
        entity.setPasswordHash(passwordEncoder.encode(request.password()));
        entity.setRealName(request.realName());
        entity.setPhone(request.phone());
        entity.setEmail(request.email());
        entity.setDepartmentId(request.departmentId());
        entity.setStatus(UserStatus.ENABLED);
        entity.setCreatedAt(LocalDateTime.now());
        entity.setUpdatedAt(entity.getCreatedAt());
        entity.setDeleted(0);
        entity.setVersion(0);
        try {
            userMapper.insert(entity);
        } catch (DuplicateKeyException exception) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "username or phone already exists");
        }
        return toVo(entity);
    }

    @Transactional
    public UserVo update(Long id, UserUpdateRequest request, CurrentUser operator) {
        UserEntity entity = userMapper.selectByIdActive(id);
        if (entity == null || !canAccess(entity, operator)) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "user not found");
        }
        ensureDepartment(request.departmentId());
        entity.setRealName(request.realName());
        entity.setPhone(request.phone());
        entity.setEmail(request.email());
        entity.setDepartmentId(request.departmentId());
        entity.setUpdatedAt(LocalDateTime.now());
        if (userMapper.updateById(entity) != 1) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "user was modified by another request");
        }
        permissionCacheService.evict(id);
        return toVo(entity);
    }

    @Transactional
    public void changeStatus(Long id, UserStatus status) {
        UserEntity entity = userMapper.selectByIdActive(id);
        if (entity == null) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "user not found");
        }
        entity.setStatus(status);
        entity.setUpdatedAt(LocalDateTime.now());
        if (userMapper.updateById(entity) != 1) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "user was modified by another request");
        }
        permissionCacheService.evict(id);
    }

    @Transactional
    public void resetPassword(Long id, String password) {
        UserEntity entity = userMapper.selectByIdActive(id);
        if (entity == null) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "user not found");
        }
        entity.setPasswordHash(passwordEncoder.encode(password));
        entity.setUpdatedAt(LocalDateTime.now());
        if (userMapper.updateById(entity) != 1) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "user was modified by another request");
        }
    }

    @Transactional
    public void delete(Long id, CurrentUser operator) {
        UserEntity entity = userMapper.selectByIdActive(id);
        if (entity == null || !canAccess(entity, operator)) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "user not found");
        }
        if (id.equals(operator.id())) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "current user cannot be deleted");
        }
        if (userMapper.deleteById(id) != 1) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "user was modified by another request");
        }
        permissionCacheService.evict(id);
    }

    private void applyDataScope(LambdaQueryWrapper<UserEntity> query, CurrentUser currentUser) {
        if (currentUser.dataScope() == DataScope.ALL) {
            return;
        }
        if (currentUser.dataScope() == DataScope.SELF) {
            query.eq(UserEntity::getId, currentUser.id());
            return;
        }
        query.in(UserEntity::getDepartmentId, departmentMapper.selectDescendantIds(currentUser.departmentId()));
    }

    private boolean canAccess(UserEntity entity, CurrentUser currentUser) {
        return currentUser.dataScope() == DataScope.ALL
                || (currentUser.dataScope() == DataScope.SELF && entity.getId().equals(currentUser.id()))
                || (currentUser.dataScope() == DataScope.DEPARTMENT
                && departmentMapper.selectDescendantIds(currentUser.departmentId()).contains(entity.getDepartmentId()));
    }

    private void ensureDepartment(Long departmentId) {
        if (departmentMapper.selectById(departmentId) == null) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "department not found");
        }
    }

    private UserVo toVo(UserEntity entity) {
        DepartmentEntity department = departmentMapper.selectById(entity.getDepartmentId());
        Set<String> permissions = new HashSet<>(permissionCacheService.permissions(entity.getId()));
        return new UserVo(
                entity.getId(),
                entity.getUsername(),
                entity.getRealName(),
                entity.getPhone(),
                entity.getEmail(),
                entity.getDepartmentId(),
                department == null ? null : department.getDeptName(),
                entity.getStatus(),
                Set.copyOf(userMapper.selectRoleCodes(entity.getId())),
                Set.copyOf(permissions)
        );
    }
}
