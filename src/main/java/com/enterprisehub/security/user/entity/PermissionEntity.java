package com.enterprisehub.security.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.enterprisehub.common.persistence.BaseEntity;

@TableName("sys_permission")
public class PermissionEntity extends BaseEntity {

    private String permissionCode;
    private String permissionName;
    private String resourceType;
    private String httpMethod;
    private String pathPattern;
    private String description;

    public String getPermissionCode() { return permissionCode; }
    public void setPermissionCode(String permissionCode) { this.permissionCode = permissionCode; }
    public String getPermissionName() { return permissionName; }
    public void setPermissionName(String permissionName) { this.permissionName = permissionName; }
    public String getResourceType() { return resourceType; }
    public void setResourceType(String resourceType) { this.resourceType = resourceType; }
    public String getHttpMethod() { return httpMethod; }
    public void setHttpMethod(String httpMethod) { this.httpMethod = httpMethod; }
    public String getPathPattern() { return pathPattern; }
    public void setPathPattern(String pathPattern) { this.pathPattern = pathPattern; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
