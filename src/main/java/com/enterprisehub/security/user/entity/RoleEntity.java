package com.enterprisehub.security.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.enterprisehub.common.persistence.BaseEntity;
import com.enterprisehub.security.user.domain.DataScope;
import com.enterprisehub.security.user.domain.RoleStatus;

@TableName("sys_role")
public class RoleEntity extends BaseEntity {

    private String roleCode;
    private String roleName;
    private String description;
    private DataScope dataScope;
    private RoleStatus status;

    public String getRoleCode() { return roleCode; }
    public void setRoleCode(String roleCode) { this.roleCode = roleCode; }
    public String getRoleName() { return roleName; }
    public void setRoleName(String roleName) { this.roleName = roleName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public DataScope getDataScope() { return dataScope; }
    public void setDataScope(DataScope dataScope) { this.dataScope = dataScope; }
    public RoleStatus getStatus() { return status; }
    public void setStatus(RoleStatus status) { this.status = status; }
}
