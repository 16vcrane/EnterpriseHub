package com.enterprisehub.ai.service;

import com.enterprisehub.ai.domain.AiModelTimeoutException;
import com.enterprisehub.ai.domain.AiQueryType;
import com.enterprisehub.ai.domain.AiRiskFlag;
import com.enterprisehub.ai.vo.AiAnswerVo;
import com.enterprisehub.ai.vo.AiSourceVo;
import com.enterprisehub.common.web.CurrentUser;
import java.util.ArrayList;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("!local")
public class AiKnowledgeApplicationService {

    private static final String INJECTION_REFUSAL = "检测到可能改变系统约束的指令，无法处理该请求。";
    private static final String NO_SOURCE_ANSWER = "未找到可核验的依据，无法给出确定性结论。请提供已归档的制度文件或更具体的问题。";
    private static final String TIMEOUT_ANSWER = "AI 服务暂时不可用，未生成新的结论。请依据已列出的来源自行核验。";

    private final AiRateLimiter rateLimiter;
    private final PromptInjectionDetector promptInjectionDetector;
    private final KnowledgeRetriever knowledgeRetriever;
    private final AiGenerationGateway generationGateway;
    private final AiQueryLogApplicationService queryLogService;

    public AiKnowledgeApplicationService(
            AiRateLimiter rateLimiter,
            PromptInjectionDetector promptInjectionDetector,
            KnowledgeRetriever knowledgeRetriever,
            AiGenerationGateway generationGateway,
            AiQueryLogApplicationService queryLogService
    ) {
        this.rateLimiter = rateLimiter;
        this.promptInjectionDetector = promptInjectionDetector;
        this.knowledgeRetriever = knowledgeRetriever;
        this.generationGateway = generationGateway;
        this.queryLogService = queryLogService;
    }

    public AiAnswerVo ask(String question, CurrentUser currentUser, String traceId) {
        long startedAt = System.nanoTime();
        rateLimiter.check(currentUser.id());
        List<AiRiskFlag> riskFlags = new ArrayList<>();
        List<AiSourceVo> sources = List.of();
        String answer;
        String intentCode;

        if (promptInjectionDetector.isPromptInjection(question)) {
            riskFlags.add(AiRiskFlag.PROMPT_INJECTION);
            answer = INJECTION_REFUSAL;
            intentCode = "PROMPT_GUARD";
        } else {
            KnowledgeRetrievalResult result = knowledgeRetriever.retrieve(question);
            if (result == null || result.sources() == null || result.sources().isEmpty()) {
                riskFlags.add(AiRiskFlag.NO_RELIABLE_SOURCE);
                answer = NO_SOURCE_ANSWER;
                intentCode = "KNOWLEDGE_EMPTY";
            } else {
                sources = List.copyOf(result.sources());
                intentCode = "KNOWLEDGE_RETRIEVED";
                try {
                    answer = generationGateway.generate(result.answer());
                } catch (AiModelTimeoutException exception) {
                    riskFlags.add(AiRiskFlag.MODEL_TIMEOUT);
                    answer = TIMEOUT_ANSWER;
                }
            }
        }
        queryLogService.record(
                currentUser,
                AiQueryType.KNOWLEDGE,
                question,
                intentCode,
                null,
                answer,
                sources,
                riskFlags,
                elapsedMillis(startedAt)
        );
        return new AiAnswerVo(answer, sources, List.copyOf(riskFlags), traceId);
    }

    private long elapsedMillis(long startedAt) {
        return (System.nanoTime() - startedAt) / 1_000_000;
    }
}
