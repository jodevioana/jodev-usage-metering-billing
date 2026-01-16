package com.jodev.billing.metering.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.jodev.billing.metering.model.UsageEvent;
import com.jodev.billing.metering.persistence.AggregatedUsageRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.shaded.org.awaitility.Awaitility;

@ExtendWith(SpringExtension.class)
@SpringBootTest
@Testcontainers
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@EnabledIfSystemProperty(named = "enableTestcontainers", matches = "true")
class KafkaToPostgresIntegrationTest {

    @Container
    static final KafkaContainer kafka =
            new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.5.3"));

    @Container
    static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>(DockerImageName.parse("postgres:15-alpine"))
                    .withDatabaseName("metering")
                    .withUsername("billing")
                    .withPassword("billing");

    @DynamicPropertySource
    static void registerProps(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
        registry.add("spring.kafka.consumer.group-id", () -> "metering-it");
        registry.add("usage.ingestion.topic", () -> "usage-events-it");
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "update");
    }

    @Autowired KafkaTemplate<String, UsageEvent> kafkaTemplate;
    @Autowired AggregatedUsageRepository aggregatedUsageRepository;

    @Test
    void ingestsAndAggregatesUsage() {
        UsageEvent event =
                new UsageEvent(
                        UUID.randomUUID().toString(),
                        "cust_it",
                        "api_calls",
                        BigDecimal.ONE,
                        Instant.parse("2026-01-07T10:15:30Z"),
                        Instant.parse("2026-01-07T10:15:32Z"),
                        "it-test",
                        1);

        kafkaTemplate.send("usage-events-it", event.customerId(), event);

        Awaitility.await()
                .untilAsserted(
                        () -> {
                            var eventDate =
                                    event.eventTime().atZone(java.time.ZoneOffset.UTC).toLocalDate();
                            var aggregates =
                                    aggregatedUsageRepository
                                            .findByCustomerIdAndMetricAndEventDateBetween(
                                                    "cust_it", "api_calls", eventDate, eventDate);
                            assertThat(aggregates).isNotEmpty();
                            assertThat(aggregates.getFirst().getTotalQuantity()).isEqualByComparingTo("1");
                        });
    }
}
