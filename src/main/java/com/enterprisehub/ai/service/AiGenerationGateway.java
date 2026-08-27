package com.enterprisehub.ai.service;

import com.enterprisehub.ai.config.AiProperties;
import com.enterprisehub.ai.domain.AiModelTimeoutException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!local")
public class AiGenerationGateway {

    private final AiModelClient modelClient;
    private final Executor executor;
    private final AiProperties properties;

    public AiGenerationGateway(
            AiModelClient modelClient,
            @Qualifier("aiModelExecutor") Executor executor,
            AiProperties properties
    ) {
        this.modelClient = modelClient;
        this.executor = executor;
        this.properties = properties;
    }

    public String generate(String fallbackAnswer) {
        FutureTask<String> task = new FutureTask<>(
                () -> modelClient.generate(new AiGenerationRequest(fallbackAnswer))
        );
        executor.execute(task);
        try {
            return task.get(properties.getTimeout().toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException exception) {
            task.cancel(true);
            throw new AiModelTimeoutException();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            task.cancel(true);
            throw new AiModelTimeoutException();
        } catch (ExecutionException exception) {
            return fallbackAnswer;
        }
    }
}
