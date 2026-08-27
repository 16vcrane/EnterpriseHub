package com.enterprisehub.business.vo;

import com.enterprisehub.business.domain.AssetAction;
import java.time.LocalDateTime;

public record AssetRecordVo(
        Long id,
        Long operatorId,
        Long fromUserId,
        Long toUserId,
        Long fromDepartmentId,
        Long toDepartmentId,
        AssetAction action,
        String remark,
        LocalDateTime createdAt
) {
}
