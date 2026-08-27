package com.enterprisehub.ai.service;

import com.enterprisehub.ai.config.AiProperties;
import com.enterprisehub.ai.domain.AiQueryType;
import com.enterprisehub.ai.domain.AiRiskFlag;
import com.enterprisehub.ai.domain.SafeQueryCode;
import com.enterprisehub.ai.entity.AiQueryLogEntity;
import com.enterprisehub.ai.mapper.AiQueryLogMapper;
import com.enterprisehub.ai.vo.AiSourceVo;
import com.enterprisehub.common.web.CurrentUser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("!local")
public class AiQueryLogApplicationService {

    private final AiQueryLogMapper queryLogMapper;
    private final AiQuestionSanitizer questionSanitizer;
    private final ObjectMapper objectMapper;
    private final AiProperties properties;
    private final Clock clock;

    @Autowired
    public AiQueryLogApplicationService(
            AiQueryLogMapper queryLogMapper,
            AiQuestionSanitizer questionSanitizer,
            ObjectMapper objectMapper,
            AiProperties properties
    ) {
        this(queryLogMapper, questionSanitizer, objectMapper, properties, Clock.systemUTC());
    }

    AiQueryLogApplicationService(
            AiQueryLogMapper queryLogMapper,
            AiQuestionSanitizer questionSanitizer,
            ObjectMapper objectMapper,
            AiProperties properties,
            Clock clock
    ) {
        this.queryLogMapper = queryLogMapper;
        this.questionSanitizer = questionSanitizer;
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.clock = clock;
    }

    public void record(
            CurrentUser currentUser,
            AiQueryType queryType,
            String question,
            String intentCode,
            SafeQueryCode safeQueryCode,
            String answer,
            List<AiSourceVo> sources,
            List<AiRiskFlag> riskFlags,
            long latencyMs
    ) {
        AiQueryLogEntity entity = new AiQueryLogEntity();
        entity.setUserId(currentUser.id());
        entity.setQueryType(queryType);
        entity.setQuestion(questionSanitizer.sanitize(question));
        entity.setIntentCode(intentCode);
        entity.setSafeQueryCode(safeQueryCode == null ? null : safeQueryCode.name());
        entity.setAnswerText(questionSanitizer.sanitize(answer));
        entity.setSourceRefsJson(writeJson(sanitizeSources(sources)));
        entity.setRiskFlagsJson(writeJson(riskFlags));
        entity.setModelName(properties.getModelName());
        entity.setLatencyMs((int) Math.min(Integer.MAX_VALUE, Math.max(0, latencyMs)));
        entity.setCreatedAt(LocalDateTime.now(clock));
        queryLogMapper.insert(entity);
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value == null ? List.of() : value);
        } catch (JsonProcessingException exception) {
            return "[]";
        }
    }

    private List<AiSourceVo> sanitizeSources(List<AiSourceVo> sources) {
        if (sources == null || sources.isEmpty()) {
            return List.of();
        }
        return sources.stream()
                .map(source -> new AiSourceVo(
                        questionSanitizer.sanitize(source.reference()),
                        questionSanitizer.sanitize(source.title()),
                        questionSanitizer.sanitize(source.excerpt())
                ))
                .toList();
    }
}
