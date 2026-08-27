package com.enterprisehub.ai.vo;

import com.enterprisehub.ai.domain.AiRiskFlag;
import java.util.List;

public record AiAnswerVo(
        String answer,
        List<AiSourceVo> sources,
        List<AiRiskFlag> riskFlags,
        String traceId
) {
}
