package com.enterprisehub.business.domain;

import com.enterprisehub.common.exception.BusinessException;
import com.enterprisehub.common.exception.ErrorCode;

public final class AssetStateMachine {

    private AssetStateMachine() {
    }

    public static AssetStatus assign(AssetStatus status) {
        require(status == AssetStatus.AVAILABLE, "asset is not available");
        return AssetStatus.IN_USE;
    }

    public static AssetStatus returnToAvailable(AssetStatus status) {
        require(status == AssetStatus.IN_USE, "asset is not in use");
        return AssetStatus.AVAILABLE;
    }

    public static AssetStatus transfer(AssetStatus status) {
        require(status == AssetStatus.AVAILABLE || status == AssetStatus.IN_USE,
                "asset cannot be transferred in current status");
        return AssetStatus.IN_USE;
    }

    public static AssetStatus scrap(AssetStatus status) {
        require(status == AssetStatus.AVAILABLE || status == AssetStatus.MAINTENANCE,
                "asset cannot be scrapped in current status");
        return AssetStatus.SCRAPPED;
    }

    private static void require(boolean valid, String message) {
        if (!valid) {
            throw new BusinessException(ErrorCode.BUSINESS_CONFLICT, message);
        }
    }
}
