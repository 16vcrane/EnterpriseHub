package com.enterprisehub.ai.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.enterprisehub.ai.domain.AiQueryType;
import java.time.LocalDateTime;

@TableName("ai_query_log")
public class AiQueryLogEntity {

    @TableId
    private Long id;
    private Long userId;
    private AiQueryType queryType;
    private String question;
    private String intentCode;
    private String safeQueryCode;
    private String answerText;
    private String sourceRefsJson;
    private String riskFlagsJson;
    private String modelName;
    private Integer latencyMs;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public AiQueryType getQueryType() { return queryType; }
    public void setQueryType(AiQueryType queryType) { this.queryType = queryType; }
    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }
    public String getIntentCode() { return intentCode; }
    public void setIntentCode(String intentCode) { this.intentCode = intentCode; }
    public String getSafeQueryCode() { return safeQueryCode; }
    public void setSafeQueryCode(String safeQueryCode) { this.safeQueryCode = safeQueryCode; }
    public String getAnswerText() { return answerText; }
    public void setAnswerText(String answerText) { this.answerText = answerText; }
    public String getSourceRefsJson() { return sourceRefsJson; }
    public void setSourceRefsJson(String sourceRefsJson) { this.sourceRefsJson = sourceRefsJson; }
    public String getRiskFlagsJson() { return riskFlagsJson; }
    public void setRiskFlagsJson(String riskFlagsJson) { this.riskFlagsJson = riskFlagsJson; }
    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }
    public Integer getLatencyMs() { return latencyMs; }
    public void setLatencyMs(Integer latencyMs) { this.latencyMs = latencyMs; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
