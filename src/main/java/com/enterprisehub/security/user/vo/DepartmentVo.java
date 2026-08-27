package com.enterprisehub.security.user.vo;

import java.util.ArrayList;
import java.util.List;

public class DepartmentVo {

    private Long id;
    private Long parentId;
    private String deptCode;
    private String deptName;
    private Long leaderId;
    private Integer sortNo;
    private String status;
    private List<DepartmentVo> children = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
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
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public List<DepartmentVo> getChildren() { return children; }
    public void setChildren(List<DepartmentVo> children) { this.children = children; }
}
