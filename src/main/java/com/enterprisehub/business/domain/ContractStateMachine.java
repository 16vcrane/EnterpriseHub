package com.enterprisehub.business.domain;

import com.enterprisehub.common.exception.BusinessException;
import com.enterprisehub.common.exception.ErrorCode;

public final class ContractStateMachine {

    private ContractStateMachine() {
    }

    public static ContractStatus activate(ContractStatus status) {
        require(status == ContractStatus.DRAFT || status == ContractStatus.PENDING_APPROVAL,
                "contract cannot be activated in current status");
        return ContractStatus.ACTIVE;
    }

    public static ContractStatus terminate(ContractStatus status) {
        require(status == ContractStatus.ACTIVE || status == ContractStatus.EXPIRING,
                "contract cannot be terminated in current status");
        return ContractStatus.TERMINATED;
    }

    public static void requireEditable(ContractStatus status) {
        require(status == ContractStatus.DRAFT || status == ContractStatus.REJECTED,
                "contract is not editable");
    }

    private static void require(boolean valid, String message) {
        if (!valid) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, message);
        }
    }
}
