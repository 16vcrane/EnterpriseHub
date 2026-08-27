package com.enterprisehub.observability;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

class OperationalMetricsTest {

    @Test
    void recordsLoginApprovalMessageAndJobMetrics() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        OperationalMetrics metrics = new OperationalMetrics(registry);

        metrics.login("success");
        metrics.approvalAction("APPROVE");
        metrics.messageConsumed("audit", "success");
        metrics.recordJob("outbox_dispatch", () -> { });

        assertThat(registry.get("enterprisehub.login").tag("outcome", "success").counter().count()).isEqualTo(1.0);
        assertThat(registry.get("enterprisehub.approval.action").tag("action", "APPROVE").counter().count()).isEqualTo(1.0);
        assertThat(registry.get("enterprisehub.message.consume").tag("consumer", "audit").counter().count())
                .isEqualTo(1.0);
        assertThat(registry.get("enterprisehub.job.execution").tag("job", "outbox_dispatch").counter().count())
                .isEqualTo(1.0);
    }
}
