package com.enterprisehub.ai.vo;

import com.enterprisehub.ai.domain.AiRiskFlag;
import com.enterprisehub.ai.domain.SafeQueryCode;
import java.util.List;

public record AiStatisticsVo(
        SafeQueryCode safeQueryCode,
        String summary,
        List<AiStatisticRowVo> rows,
        List<AiSourceVo> sources,
        List<AiRiskFlag> riskFlags,
        String traceId
) {
}
