package com.enterprisehub.ai.service;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!local")
public class DeterministicAiModelClient implements AiModelClient {

    @Override
    public String generate(AiGenerationRequest request) {
        return request.fallbackAnswer();
    }
}
