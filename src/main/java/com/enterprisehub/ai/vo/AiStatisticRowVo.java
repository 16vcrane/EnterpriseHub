package com.enterprisehub.ai.vo;

import java.math.BigDecimal;

public class AiStatisticRowVo {

    private String label;
    private Long count;
    private BigDecimal amount;

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public Long getCount() { return count; }
    public void setCount(Long count) { this.count = count; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
}
