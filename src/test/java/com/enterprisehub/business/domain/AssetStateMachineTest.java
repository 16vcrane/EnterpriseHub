package com.enterprisehub.business.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.enterprisehub.common.exception.BusinessException;
import org.junit.jupiter.api.Test;

class AssetStateMachineTest {

    @Test
    void followsAssignmentReturnTransferAndScrapRules() {
        assertThat(AssetStateMachine.assign(AssetStatus.AVAILABLE)).isEqualTo(AssetStatus.IN_USE);
        assertThat(AssetStateMachine.returnToAvailable(AssetStatus.IN_USE)).isEqualTo(AssetStatus.AVAILABLE);
        assertThat(AssetStateMachine.transfer(AssetStatus.AVAILABLE)).isEqualTo(AssetStatus.IN_USE);
        assertThat(AssetStateMachine.scrap(AssetStatus.MAINTENANCE)).isEqualTo(AssetStatus.SCRAPPED);
    }

    @Test
    void rejectsDuplicateAssignmentAndRestoringScrappedAssets() {
        assertThatThrownBy(() -> AssetStateMachine.assign(AssetStatus.IN_USE))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> AssetStateMachine.returnToAvailable(AssetStatus.SCRAPPED))
                .isInstanceOf(BusinessException.class);
    }
}
