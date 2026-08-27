package com.enterprisehub.application.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.enterprisehub.application.domain.ApplicationStatus;
import com.enterprisehub.common.persistence.BaseEntity;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("business_application")
public class BusinessApplicationEntity extends BaseEntity {

    private String applicationNo;
    private String type;
    private String title;
    private Long applicantId;
    private Long departmentId;
    private BigDecimal amount;
    private String currency;
    private ApplicationStatus status;
    private String currentNodeCode;
    private String businessData;
    private LocalDateTime submittedAt;
    private LocalDateTime completedAt;

    public String getApplicationNo() { return applicationNo; }
    public void setApplicationNo(String applicationNo) { this.applicationNo = applicationNo; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public Long getApplicantId() { return applicantId; }
    public void setApplicantId(Long applicantId) { this.applicantId = applicantId; }
    public Long getDepartmentId() { return departmentId; }
    public void setDepartmentId(Long departmentId) { this.departmentId = departmentId; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public ApplicationStatus getStatus() { return status; }
    public void setStatus(ApplicationStatus status) { this.status = status; }
    public String getCurrentNodeCode() { return currentNodeCode; }
    public void setCurrentNodeCode(String currentNodeCode) { this.currentNodeCode = currentNodeCode; }
    public String getBusinessData() { return businessData; }
    public void setBusinessData(String businessData) { this.businessData = businessData; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
}
