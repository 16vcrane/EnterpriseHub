package com.enterprisehub.business.service;

import com.enterprisehub.application.domain.ApplicationStatus;
import com.enterprisehub.application.entity.BusinessApplicationEntity;
import com.enterprisehub.application.mapper.BusinessApplicationMapper;
import com.enterprisehub.common.exception.BusinessException;
import com.enterprisehub.common.exception.ErrorCode;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!local")
public class BusinessApplicationApprovalChecker {

    private final BusinessApplicationMapper applicationMapper;

    public BusinessApplicationApprovalChecker(BusinessApplicationMapper applicationMapper) {
        this.applicationMapper = applicationMapper;
    }

    public BusinessApplicationEntity required(Long applicationId) {
        BusinessApplicationEntity application = applicationMapper.selectById(applicationId);
        if (application == null) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "application not found");
        }
        return application;
    }

    public BusinessApplicationEntity requireApproved(Long applicationId) {
        BusinessApplicationEntity application = required(applicationId);
        if (application.getStatus() != ApplicationStatus.APPROVED) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, "linked application is not approved");
        }
        return application;
    }
}
