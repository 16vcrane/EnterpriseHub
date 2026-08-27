package com.enterprisehub.application.domain;

import com.enterprisehub.common.exception.BusinessException;
import com.enterprisehub.common.exception.ErrorCode;

public final class ApplicationStateMachine {

    private ApplicationStateMachine() {
    }

    public static ApplicationStatus startSubmission(ApplicationStatus status) {
        require(status == ApplicationStatus.DRAFT, "application must be a draft before submission");
        return ApplicationStatus.SUBMITTED;
    }

    public static ApplicationStatus startWorkflow(ApplicationStatus status) {
        require(status == ApplicationStatus.SUBMITTED, "application must be submitted before workflow starts");
        return ApplicationStatus.PROCESSING;
    }

    public static ApplicationStatus approve(ApplicationStatus status) {
        require(status == ApplicationStatus.PROCESSING, "only processing applications can be approved");
        return ApplicationStatus.APPROVED;
    }

    public static ApplicationStatus reject(ApplicationStatus status) {
        require(status == ApplicationStatus.PROCESSING, "only processing applications can be rejected");
        return ApplicationStatus.REJECTED;
    }

    public static ApplicationStatus cancel(ApplicationStatus status) {
        require(
                status == ApplicationStatus.SUBMITTED
                        || status == ApplicationStatus.PROCESSING
                        || status == ApplicationStatus.APPROVED,
                "application cannot be cancelled in current status"
        );
        return ApplicationStatus.CANCELLED;
    }

    public static ApplicationStatus complete(ApplicationStatus status) {
        require(status == ApplicationStatus.APPROVED, "only approved applications can be completed");
        return ApplicationStatus.COMPLETED;
    }

    public static ApplicationStatus returnToDraft(ApplicationStatus status) {
        require(status == ApplicationStatus.REJECTED, "only rejected applications can return to draft");
        return ApplicationStatus.DRAFT;
    }

    public static void requireEditable(ApplicationStatus status) {
        require(
                status == ApplicationStatus.DRAFT || status == ApplicationStatus.REJECTED,
                "application is not editable"
        );
    }

    public static void requireDeletable(ApplicationStatus status) {
        require(status == ApplicationStatus.DRAFT, "only drafts can be deleted");
    }

    private static void require(boolean valid, String message) {
        if (!valid) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, message);
        }
    }
}
