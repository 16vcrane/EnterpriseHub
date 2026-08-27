package com.enterprisehub.business.service;

import com.enterprisehub.observability.OperationalMetrics;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Profile("!local")
public class ContractExpiryJob {

    private final ContractApplicationService contractApplicationService;
    private final OperationalMetrics operationalMetrics;

    public ContractExpiryJob(
            ContractApplicationService contractApplicationService,
            OperationalMetrics operationalMetrics
    ) {
        this.contractApplicationService = contractApplicationService;
        this.operationalMetrics = operationalMetrics;
    }

    @Scheduled(cron = "${enterprise.contract-expiry.cron:0 0 1 * * *}")
    @SchedulerLock(name = "contractExpiryJob", lockAtMostFor = "PT10M")
    public void markExpiringContracts() {
        operationalMetrics.recordJob("contract_expiry", contractApplicationService::markExpiringContracts);
    }
}
