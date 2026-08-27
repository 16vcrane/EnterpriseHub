package com.enterprisehub.outbox.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.enterprisehub.common.web.TraceId;
import com.enterprisehub.outbox.domain.OutboxEventType;
import com.enterprisehub.outbox.entity.OutboxEventEntity;
import com.enterprisehub.outbox.mapper.OutboxEventMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.Map;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

class OutboxEventServiceTest {

    @AfterEach
    void clearTraceId() {
        MDC.remove(TraceId.MDC_KEY);
    }

    @Test
    void restoresTheOriginalTraceIdAndBusinessPayloadInTheEnvelope() {
        OutboxEventMapper mapper = mock(OutboxEventMapper.class);
        OutboxEventService service = new OutboxEventService(mapper, new ObjectMapper());
        MDC.put(TraceId.MDC_KEY, "trace-123");
        service.record(
                OutboxEventType.APPLICATION_SUBMITTED,
                99L,
                Map.of("applicationId", 99L, "applicationNo", "APP-1", "applicantId", 7L, "type", "EXPENSE")
        );

        ArgumentCaptor<OutboxEventEntity> eventCaptor = ArgumentCaptor.forClass(OutboxEventEntity.class);
        verify(mapper).insert(eventCaptor.capture());
        OutboxEventEntity event = eventCaptor.getValue();
        event.setCreatedAt(LocalDateTime.of(2026, 8, 25, 9, 30));
        var envelope = service.envelope(event);

        assertThat(envelope.traceId()).isEqualTo("trace-123");
        assertThat(envelope.payload().path("applicationNo").asText()).isEqualTo("APP-1");
        assertThat(envelope.aggregateId()).isEqualTo(99L);
    }
}
