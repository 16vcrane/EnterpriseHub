package com.enterprisehub.security.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.enterprisehub.common.persistence.BaseEntity;
import com.enterprisehub.security.user.domain.DepartmentStatus;

@TableName("sys_department")
public class DepartmentEntity extends BaseEntity {

    private Long parentId;
    private String deptCode;
    private String deptName;
    private Long leaderId;
    private Integer sortNo;
    private DepartmentStatus status;

    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }
    public String getDeptCode() { return deptCode; }
    public void setDeptCode(String deptCode) { this.deptCode = deptCode; }
    public String getDeptName() { return deptName; }
    public void setDeptName(String deptName) { this.deptName = deptName; }
    public Long getLeaderId() { return leaderId; }
    public void setLeaderId(Long leaderId) { this.leaderId = leaderId; }
    public Integer getSortNo() { return sortNo; }
    public void setSortNo(Integer sortNo) { this.sortNo = sortNo; }
    public DepartmentStatus getStatus() { return status; }
    public void setStatus(DepartmentStatus status) { this.status = status; }
}
