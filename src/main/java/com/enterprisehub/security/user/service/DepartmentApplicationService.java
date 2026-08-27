package com.enterprisehub.security.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.enterprisehub.common.exception.BusinessException;
import com.enterprisehub.common.exception.ErrorCode;
import com.enterprisehub.security.user.dto.DepartmentCreateRequest;
import com.enterprisehub.security.user.dto.DepartmentUpdateRequest;
import com.enterprisehub.security.user.entity.DepartmentEntity;
import com.enterprisehub.security.user.mapper.DepartmentMapper;
import com.enterprisehub.security.user.mapper.UserMapper;
import com.enterprisehub.security.user.vo.DepartmentVo;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("!local")
public class DepartmentApplicationService {

    private final DepartmentMapper departmentMapper;
    private final UserMapper userMapper;

    public DepartmentApplicationService(DepartmentMapper departmentMapper, UserMapper userMapper) {
        this.departmentMapper = departmentMapper;
        this.userMapper = userMapper;
    }

    public List<DepartmentVo> tree() {
        List<DepartmentEntity> departments = departmentMapper.selectAllActive();
        Map<Long, DepartmentVo> nodes = new HashMap<>();
        departments.forEach(department -> nodes.put(department.getId(), toVo(department)));
        List<DepartmentVo> roots = new ArrayList<>();
        departments.forEach(department -> {
            DepartmentVo node = nodes.get(department.getId());
            if (department.getParentId() == null) {
                roots.add(node);
            } else {
                DepartmentVo parent = nodes.get(department.getParentId());
                if (parent == null) {
                    roots.add(node);
                } else {
                    parent.getChildren().add(node);
                }
            }
        });
        return roots;
    }

    @Transactional
    public DepartmentVo create(DepartmentCreateRequest request) {
        ensureParent(request.parentId());
        DepartmentEntity entity = new DepartmentEntity();
        entity.setParentId(request.parentId());
        entity.setDeptCode(request.deptCode());
        entity.setDeptName(request.deptName());
        entity.setLeaderId(request.leaderId());
        entity.setSortNo(request.sortNo() == null ? 0 : request.sortNo());
        entity.setStatus(com.enterprisehub.security.user.domain.DepartmentStatus.ENABLED);
        entity.setCreatedAt(LocalDateTime.now());
        entity.setUpdatedAt(entity.getCreatedAt());
        entity.setDeleted(0);
        entity.setVersion(0);
        try {
            departmentMapper.insert(entity);
        } catch (DuplicateKeyException exception) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "department code already exists");
        }
        return toVo(entity);
    }

    @Transactional
    public DepartmentVo update(Long id, DepartmentUpdateRequest request) {
        DepartmentEntity entity = getRequired(id);
        if (id.equals(request.parentId())) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "department cannot be its own parent");
        }
        if (request.parentId() != null && departmentMapper.selectDescendantIds(id).contains(request.parentId())) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "department cannot be moved under its descendant");
        }
        ensureParent(request.parentId());
        entity.setParentId(request.parentId());
        entity.setDeptName(request.deptName());
        entity.setLeaderId(request.leaderId());
        entity.setSortNo(request.sortNo() == null ? 0 : request.sortNo());
        entity.setUpdatedAt(LocalDateTime.now());
        if (departmentMapper.updateById(entity) != 1) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "department was modified by another request");
        }
        return toVo(entity);
    }

    @Transactional
    public void delete(Long id) {
        DepartmentEntity entity = getRequired(id);
        if (!departmentMapper.selectDescendantIds(id).equals(List.of(id))) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "department must be empty before deletion");
        }
        if (userMapper.selectCount(new LambdaQueryWrapper<com.enterprisehub.security.user.entity.UserEntity>()
                .eq(com.enterprisehub.security.user.entity.UserEntity::getDepartmentId, id)) > 0) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "department still has users");
        }
        if (departmentMapper.deleteById(entity.getId()) != 1) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "department was modified by another request");
        }
    }

    private DepartmentEntity getRequired(Long id) {
        DepartmentEntity entity = departmentMapper.selectById(id);
        if (entity == null || entity.getDeleted() != null && entity.getDeleted() != 0) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "department not found");
        }
        return entity;
    }

    private void ensureParent(Long parentId) {
        if (parentId != null && departmentMapper.selectById(parentId) == null) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "parent department not found");
        }
    }

    private DepartmentVo toVo(DepartmentEntity entity) {
        DepartmentVo vo = new DepartmentVo();
        vo.setId(entity.getId());
        vo.setParentId(entity.getParentId());
        vo.setDeptCode(entity.getDeptCode());
        vo.setDeptName(entity.getDeptName());
        vo.setLeaderId(entity.getLeaderId());
        vo.setSortNo(entity.getSortNo());
        vo.setStatus(entity.getStatus() == null ? null : entity.getStatus().name());
        return vo;
    }
}
