package com.enterprisehub.business.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.enterprisehub.business.domain.ExpenseFinanceStatus;
import com.enterprisehub.common.persistence.BaseEntity;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("expense")
public class ExpenseEntity extends BaseEntity {

    private Long applicationId;
    private String expenseNo;
    private String expenseType;
    private BigDecimal totalAmount;
    private String currency;
    private Integer invoiceCount;
    private ExpenseFinanceStatus financeStatus;
    private LocalDateTime reimbursementAt;

    public Long getApplicationId() { return applicationId; }
    public void setApplicationId(Long applicationId) { this.applicationId = applicationId; }
    public String getExpenseNo() { return expenseNo; }
    public void setExpenseNo(String expenseNo) { this.expenseNo = expenseNo; }
    public String getExpenseType() { return expenseType; }
    public void setExpenseType(String expenseType) { this.expenseType = expenseType; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public Integer getInvoiceCount() { return invoiceCount; }
    public void setInvoiceCount(Integer invoiceCount) { this.invoiceCount = invoiceCount; }
    public ExpenseFinanceStatus getFinanceStatus() { return financeStatus; }
    public void setFinanceStatus(ExpenseFinanceStatus financeStatus) { this.financeStatus = financeStatus; }
    public LocalDateTime getReimbursementAt() { return reimbursementAt; }
    public void setReimbursementAt(LocalDateTime reimbursementAt) { this.reimbursementAt = reimbursementAt; }
}
