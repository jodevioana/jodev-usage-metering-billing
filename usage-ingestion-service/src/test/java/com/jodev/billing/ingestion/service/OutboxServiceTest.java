package com.jodev.billing.ingestion.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.jodev.billing.ingestion.model.UsageEvent;
import com.jodev.billing.ingestion.persistence.OutboxEventEntity;
import com.jodev.billing.ingestion.persistence.OutboxEventRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.dao.DataIntegrityViolationException;

class OutboxServiceTest {

    private OutboxEventRepository repository;
    private ObjectMapper objectMapper;
    private SimpleMeterRegistry meterRegistry;
    private OutboxService service;

    @BeforeEach
    void setup() {
        repository = Mockito.mock(OutboxEventRepository.class);
        objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        meterRegistry = new SimpleMeterRegistry();
        service = new OutboxService(
                repository, objectMapper, meterRegistry, "usage.events.outbox.pending", "usage.events.duplicate");
    }

    @Test
    void enqueuesCurrentEventIncrementsPendingCounter() {
        when(repository.saveAndFlush(any(OutboxEventEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.enqueue(currentEvent());

        assertThat(meterRegistry.counter("usage.events.outbox.pending").count()).isEqualTo(1);
        assertThat(meterRegistry.counter("usage.events.duplicate").count()).isEqualTo(0);
    }

    @Test
    void ignoresDuplicateAndIncrementsDuplicateCounter() {
        doThrow(new DataIntegrityViolationException("duplicate"))
                .when(repository)
                .saveAndFlush(any(OutboxEventEntity.class));

        service.enqueue(currentEvent());

        assertThat(meterRegistry.counter("usage.events.outbox.pending").count()).isEqualTo(0);
        assertThat(meterRegistry.counter("usage.events.duplicate").count()).isEqualTo(1);
    }

    @Test
    void enqueuesLateEventSameAsCurrent() {
        when(repository.saveAndFlush(any(OutboxEventEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.enqueue(lateEvent());

        assertThat(meterRegistry.counter("usage.events.outbox.pending").count()).isEqualTo(1);
    }

    private UsageEvent currentEvent() {
        return new UsageEvent(
                "evt-outbox-1",
                "cust-1",
                "api_calls",
                BigDecimal.ONE,
                Instant.parse("2026-01-16T10:00:00Z"),
                Instant.parse("2026-01-16T10:00:01Z"),
                "test",
                1);
    }

    private UsageEvent lateEvent() {
        return new UsageEvent(
                "evt-outbox-late",
                "cust-1",
                "api_calls",
                BigDecimal.ONE,
                Instant.parse("2020-01-01T00:00:00Z"),
                Instant.parse("2026-01-16T10:00:01Z"),
                "test",
                1);
    }
}
