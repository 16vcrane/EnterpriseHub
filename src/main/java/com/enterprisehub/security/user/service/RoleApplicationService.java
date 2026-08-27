package com.enterprisehub.security.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.enterprisehub.common.exception.BusinessException;
import com.enterprisehub.common.exception.ErrorCode;
import com.enterprisehub.security.user.dto.RoleCreateRequest;
import com.enterprisehub.security.user.dto.RolePermissionRequest;
import com.enterprisehub.security.user.dto.UserRolesRequest;
import com.enterprisehub.security.user.entity.PermissionEntity;
import com.enterprisehub.security.user.entity.RoleEntity;
import com.enterprisehub.security.user.mapper.PermissionMapper;
import com.enterprisehub.security.user.mapper.RoleMapper;
import com.enterprisehub.security.user.mapper.UserMapper;
import com.enterprisehub.security.user.vo.PermissionVo;
import com.enterprisehub.security.user.vo.RoleVo;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("!local")
public class RoleApplicationService {

    private final RoleMapper roleMapper;
    private final PermissionMapper permissionMapper;
    private final UserMapper userMapper;
    private final PermissionCacheService permissionCacheService;

    public RoleApplicationService(
            RoleMapper roleMapper,
            PermissionMapper permissionMapper,
            UserMapper userMapper,
            PermissionCacheService permissionCacheService
    ) {
        this.roleMapper = roleMapper;
        this.permissionMapper = permissionMapper;
        this.userMapper = userMapper;
        this.permissionCacheService = permissionCacheService;
    }

    public List<RoleVo> roles() {
        return roleMapper.selectList(new LambdaQueryWrapper<RoleEntity>()
                        .orderByAsc(RoleEntity::getId))
                .stream()
                .map(role -> new RoleVo(
                        role.getId(),
                        role.getRoleCode(),
                        role.getRoleName(),
                        role.getDescription(),
                        role.getDataScope(),
                        role.getStatus() == null ? null : role.getStatus().name()
                ))
                .toList();
    }

    @Transactional
    public RoleVo create(RoleCreateRequest request) {
        RoleEntity entity = new RoleEntity();
        entity.setRoleCode(request.roleCode());
        entity.setRoleName(request.roleName());
        entity.setDescription(request.description());
        entity.setDataScope(request.dataScope());
        entity.setStatus(com.enterprisehub.security.user.domain.RoleStatus.ENABLED);
        entity.setCreatedAt(LocalDateTime.now());
        entity.setUpdatedAt(entity.getCreatedAt());
        entity.setDeleted(0);
        entity.setVersion(0);
        try {
            roleMapper.insert(entity);
        } catch (DuplicateKeyException exception) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "role code already exists");
        }
        return toVo(entity);
    }

    public List<PermissionVo> permissions() {
        return permissionMapper.selectAllActive().stream().map(permission -> new PermissionVo(
                permission.getId(),
                permission.getPermissionCode(),
                permission.getPermissionName(),
                permission.getResourceType(),
                permission.getHttpMethod(),
                permission.getPathPattern(),
                permission.getDescription()
        )).toList();
    }

    @Transactional
    public void setRolePermissions(Long roleId, RolePermissionRequest request) {
        getRequired(roleId);
        request.permissionIds().forEach(id -> {
            if (permissionMapper.selectById(id) == null) {
                throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "permission not found: " + id);
            }
        });
        roleMapper.deleteRolePermissions(roleId);
        request.permissionIds().forEach(permissionId -> roleMapper.insertRolePermission(roleId, permissionId));
        permissionCacheService.evictUsersByRole(roleId);
    }

    @Transactional
    public void setUserRoles(Long userId, UserRolesRequest request) {
        if (userMapper.selectByIdActive(userId) == null) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "user not found");
        }
        request.roleIds().forEach(id -> {
            if (roleMapper.selectById(id) == null) {
                throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "role not found: " + id);
            }
        });
        roleMapper.deleteUserRoles(userId);
        request.roleIds().forEach(roleId -> roleMapper.insertUserRole(userId, roleId));
        permissionCacheService.evict(userId);
    }

    private RoleEntity getRequired(Long id) {
        RoleEntity entity = roleMapper.selectById(id);
        if (entity == null || entity.getDeleted() != null && entity.getDeleted() != 0) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "role not found");
        }
        return entity;
    }

    private RoleVo toVo(RoleEntity role) {
        return new RoleVo(
                role.getId(),
                role.getRoleCode(),
                role.getRoleName(),
                role.getDescription(),
                role.getDataScope(),
                role.getStatus() == null ? null : role.getStatus().name()
        );
    }
}
