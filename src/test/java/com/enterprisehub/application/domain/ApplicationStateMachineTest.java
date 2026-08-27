package com.enterprisehub.application.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.enterprisehub.common.exception.BusinessException;
import org.junit.jupiter.api.Test;

class ApplicationStateMachineTest {

    @Test
    void followsTheConfiguredApplicationLifecycle() {
        ApplicationStatus submitted = ApplicationStateMachine.startSubmission(ApplicationStatus.DRAFT);
        ApplicationStatus processing = ApplicationStateMachine.startWorkflow(submitted);

        assertThat(processing).isEqualTo(ApplicationStatus.PROCESSING);
        assertThat(ApplicationStateMachine.approve(processing)).isEqualTo(ApplicationStatus.APPROVED);
        assertThat(ApplicationStateMachine.reject(processing)).isEqualTo(ApplicationStatus.REJECTED);
        assertThat(ApplicationStateMachine.returnToDraft(ApplicationStatus.REJECTED))
                .isEqualTo(ApplicationStatus.DRAFT);
        assertThat(ApplicationStateMachine.cancel(ApplicationStatus.APPROVED))
                .isEqualTo(ApplicationStatus.CANCELLED);
        assertThat(ApplicationStateMachine.complete(ApplicationStatus.APPROVED))
                .isEqualTo(ApplicationStatus.COMPLETED);
    }

    @Test
    void rejectsIllegalTransitions() {
        assertThatThrownBy(() -> ApplicationStateMachine.startSubmission(ApplicationStatus.PROCESSING))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> ApplicationStateMachine.approve(ApplicationStatus.DRAFT))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> ApplicationStateMachine.requireDeletable(ApplicationStatus.PROCESSING))
                .isInstanceOf(BusinessException.class);
    }
}
