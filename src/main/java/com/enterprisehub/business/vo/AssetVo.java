package com.enterprisehub.business.vo;

import com.enterprisehub.business.domain.AssetStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record AssetVo(
        Long id,
        String assetNo,
        String assetName,
        String categoryCode,
        String serialNo,
        BigDecimal purchaseAmount,
        LocalDate purchaseDate,
        String location,
        AssetStatus status,
        Long custodianId,
        Long departmentId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        Integer version
) {
}
