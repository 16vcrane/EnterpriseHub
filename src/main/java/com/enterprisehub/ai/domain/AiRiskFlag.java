package com.enterprisehub.ai.domain;

public enum AiRiskFlag {
    PROMPT_INJECTION,
    NO_RELIABLE_SOURCE,
    MODEL_TIMEOUT,
    OUT_OF_SCOPE_DEPARTMENT,
    UNSUPPORTED_QUERY,
    MISSING_ATTACHMENT,
    MISSING_AMOUNT
}
