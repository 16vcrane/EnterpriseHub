package com.enterprisehub.business.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.enterprisehub.common.exception.BusinessException;
import org.junit.jupiter.api.Test;

class ContractStateMachineTest {

    @Test
    void activatesAndTerminatesThroughConfiguredStates() {
        assertThat(ContractStateMachine.activate(ContractStatus.DRAFT)).isEqualTo(ContractStatus.ACTIVE);
        assertThat(ContractStateMachine.terminate(ContractStatus.ACTIVE)).isEqualTo(ContractStatus.TERMINATED);
        assertThat(ContractStateMachine.terminate(ContractStatus.EXPIRING)).isEqualTo(ContractStatus.TERMINATED);
    }

    @Test
    void rejectsInvalidContractTransitions() {
        assertThatThrownBy(() -> ContractStateMachine.activate(ContractStatus.EXPIRED))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> ContractStateMachine.requireEditable(ContractStatus.ACTIVE))
                .isInstanceOf(BusinessException.class);
    }
}
