package com.enterprisehub.outbox.domain;

public enum OutboxEventType {
    APPLICATION_SUBMITTED("BUSINESS_APPLICATION", "enterprise.application.submitted"),
    APPLICATION_APPROVED("BUSINESS_APPLICATION", "enterprise.application.approved"),
    APPLICATION_REJECTED("BUSINESS_APPLICATION", "enterprise.application.rejected"),
    APPLICATION_COMPLETED("BUSINESS_APPLICATION", "enterprise.application.completed"),
    CONTRACT_EXPIRING("CONTRACT", "enterprise.contract.expiring"),
    ASSET_ASSIGNED("ASSET", "enterprise.asset.assigned"),
    ASSET_RETURNED("ASSET", "enterprise.asset.returned"),
    EXPENSE_REIMBURSED("EXPENSE", "enterprise.expense.reimbursed"),
    FILE_UPLOADED("FILE_OBJECT", "enterprise.file.uploaded");

    private final String aggregateType;
    private final String routingKey;

    OutboxEventType(String aggregateType, String routingKey) {
        this.aggregateType = aggregateType;
        this.routingKey = routingKey;
    }

    public String aggregateType() {
        return aggregateType;
    }

    public String routingKey() {
        return routingKey;
    }
}
