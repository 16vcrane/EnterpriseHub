package com.enterprisehub.ai.vo;

import com.enterprisehub.ai.domain.AiRiskFlag;
import java.util.List;

public record AiApprovalAssistVo(
        String summary,
        List<String> riskHints,
        String suggestion,
        List<AiSourceVo> sources,
        List<AiRiskFlag> riskFlags,
        String traceId
) {
}
