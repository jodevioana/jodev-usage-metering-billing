package com.jodev.billing.ingestion.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.jodev.billing.ingestion.model.UsageEvent;
import com.jodev.billing.ingestion.persistence.OutboxEventRepository;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {
            "spring.datasource.url=jdbc:h2:mem:ingestion;MODE=PostgreSQL;DATABASE_TO_UPPER=false;DB_CLOSE_DELAY=-1",
            "spring.datasource.driverClassName=org.h2.Driver",
            "spring.jpa.hibernate.ddl-auto=create-drop",
            "spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect",
            "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration",
            "spring.jpa.properties.hibernate.connection.autocommit=true"
        })
@Import(OutboxServiceJpaIntegrationTest.TestConfig.class)
class OutboxServiceJpaIntegrationTest {

    @Autowired
    private OutboxService service;

    @Autowired
    private OutboxEventRepository repository;

    @Autowired
    private SimpleMeterRegistry meterRegistry;

    @BeforeEach
    @Transactional
    void clean() {
        repository.deleteAll();
    }

    @Test
    void persistsAndCountsPending() {
        var event = sampleEvent("evt-jpa-1");
        var pendingBefore = meterRegistry.counter("usage.events.outbox.pending").count();

        service.enqueue(event);

        assertThat(repository.count()).isEqualTo(1);
        assertThat(meterRegistry.counter("usage.events.outbox.pending").count()).isEqualTo(pendingBefore + 1);
        assertThat(meterRegistry.counter("usage.events.duplicate").count()).isEqualTo(0);
    }

    @Test
    void ignoresDuplicateWithoutRollback() {
        var event = sampleEvent("evt-jpa-dup");
        var pendingBefore = meterRegistry.counter("usage.events.outbox.pending").count();
        var duplicateBefore = meterRegistry.counter("usage.events.duplicate").count();

        service.enqueue(event);
        service.enqueue(event); // duplicate event_id should hit unique constraint

        assertThat(repository.count()).isEqualTo(1);
        assertThat(meterRegistry.counter("usage.events.outbox.pending").count()).isEqualTo(pendingBefore + 1);
        assertThat(meterRegistry.counter("usage.events.duplicate").count()).isEqualTo(duplicateBefore + 1);
    }

    private UsageEvent sampleEvent(String id) {
        return new UsageEvent(
                id,
                "cust-jpa",
                "api_calls",
                BigDecimal.ONE,
                Instant.parse("2026-01-16T10:00:00Z"),
                Instant.parse("2026-01-16T10:00:01Z"),
                "integration-test",
                1);
    }

    static class TestConfig {
        @Bean
        @Primary
        MeterRegistry meterRegistry() {
            return new SimpleMeterRegistry();
        }

        @Bean
        OutboxService outboxService(
                OutboxEventRepository repository, SimpleMeterRegistry meterRegistry) {
            var objectMapper = new com.fasterxml.jackson.databind.ObjectMapper()
                    .registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());
            return new OutboxService(
                    repository, objectMapper, meterRegistry, "usage.events.outbox.pending", "usage.events.duplicate");
        }

        @Bean
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, UsageEvent> kafkaTemplate() {
            return Mockito.mock(KafkaTemplate.class);
        }
    }
}
