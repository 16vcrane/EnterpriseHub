package com.enterprisehub.ai.service;

import com.enterprisehub.ai.vo.AiSourceVo;
import java.util.List;

public record KnowledgeRetrievalResult(
        String answer,
        List<AiSourceVo> sources
) {
}
