package com.enterprisehub.observability;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!local")
public class OperationalMetrics {

    private final MeterRegistry meterRegistry;

    public OperationalMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    @PostConstruct
    void registerExpectedMeters() {
        for (String outcome : new String[] {"success", "invalid_credentials", "rate_limited"}) {
            Counter.builder("enterprisehub.login").tag("outcome", outcome).register(meterRegistry);
        }
        for (String action : new String[] {"CLAIM", "APPROVE", "REJECT"}) {
            Counter.builder("enterprisehub.approval.action").tag("action", action).register(meterRegistry);
        }
        for (String consumer : new String[] {"notification", "audit", "statistics"}) {
            for (String outcome : new String[] {"success", "duplicate", "retry", "failure"}) {
                Counter.builder("enterprisehub.message.consume")
                        .tag("consumer", consumer)
                        .tag("outcome", outcome)
                        .register(meterRegistry);
            }
        }
        for (String job : new String[] {"outbox_dispatch", "contract_expiry"}) {
            for (String outcome : new String[] {"success", "failure"}) {
                Counter.builder("enterprisehub.job.execution")
                        .tag("job", job)
                        .tag("outcome", outcome)
                        .register(meterRegistry);
                Timer.builder("enterprisehub.job.duration")
                        .tag("job", job)
                        .tag("outcome", outcome)
                        .register(meterRegistry);
            }
        }
    }

    public void login(String outcome) {
        increment("enterprisehub.login", "outcome", outcome);
    }

    public void approvalAction(String action) {
        increment("enterprisehub.approval.action", "action", action);
    }

    public void messageConsumed(String consumer, String outcome) {
        Counter.builder("enterprisehub.message.consume")
                .tag("consumer", consumer)
                .tag("outcome", outcome)
                .register(meterRegistry)
                .increment();
    }

    public void recordJob(String job, Runnable operation) {
        Timer.Sample sample = Timer.start(meterRegistry);
        String outcome = "success";
        try {
            operation.run();
        } catch (RuntimeException exception) {
            outcome = "failure";
            throw exception;
        } finally {
            Counter.builder("enterprisehub.job.execution")
                    .tag("job", job)
                    .tag("outcome", outcome)
                    .register(meterRegistry)
                    .increment();
            sample.stop(Timer.builder("enterprisehub.job.duration")
                    .tag("job", job)
                    .tag("outcome", outcome)
                    .register(meterRegistry));
        }
    }

    private void increment(String name, String tagName, String tagValue) {
        Counter.builder(name)
                .tag(tagName, tagValue)
                .register(meterRegistry)
                .increment();
    }
}
