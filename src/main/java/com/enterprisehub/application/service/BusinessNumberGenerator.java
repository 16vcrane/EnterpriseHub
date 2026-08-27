package com.enterprisehub.application.service;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class BusinessNumberGenerator {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.BASIC_ISO_DATE;

    public String nextApplicationNo() {
        return next("APP");
    }

    public String nextWorkflowInstanceNo() {
        return next("WFI");
    }

    public String nextApprovalTaskNo() {
        return next("APT");
    }

    public String nextContractNo() {
        return next("CON");
    }

    public String nextAssetNo() {
        return next("AST");
    }

    public String nextExpenseNo() {
        return next("EXP");
    }

    private String next(String prefix) {
        return prefix + "-" + LocalDate.now(ZoneOffset.UTC).format(DATE_FORMAT)
                + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }
}
