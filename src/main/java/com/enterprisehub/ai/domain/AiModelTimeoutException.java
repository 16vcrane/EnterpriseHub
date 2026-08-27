package com.enterprisehub.ai.domain;

public class AiModelTimeoutException extends RuntimeException {

    public AiModelTimeoutException() {
        super("AI model request timed out");
    }
}
