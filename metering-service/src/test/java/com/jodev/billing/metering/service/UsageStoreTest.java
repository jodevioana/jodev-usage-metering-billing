package com.jodev.billing.metering.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.jodev.billing.metering.model.UsageEvent;
import com.jodev.billing.metering.persistence.AggregatedUsageEntity;
import com.jodev.billing.metering.persistence.AggregatedUsageRepository;
import com.jodev.billing.metering.persistence.ProcessedEventRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UsageStoreTest {

    private AggregatedUsageRepository aggregatedUsageRepository;
    private ProcessedEventRepository processedEventRepository;
    private SimpleMeterRegistry meterRegistry;

    @BeforeEach
    void setup() {
        aggregatedUsageRepository = mock(AggregatedUsageRepository.class);
        processedEventRepository = mock(ProcessedEventRepository.class);
        meterRegistry = new SimpleMeterRegistry();
    }

    @Test
    void incrementsDuplicateAndReturnsExistingAggregate() {
        var event = sampleEvent("evt-dup", Instant.now());
        var existing =
                new AggregatedUsageEntity(
                        "key",
                        event.customerId(),
                        event.metric(),
                        LocalDate.now(),
                        new BigDecimal("2"),
                        event.eventTime(),
                        event.eventTime(),
                        event.eventTime());
        when(processedEventRepository.existsById(event.eventId())).thenReturn(true);
        when(aggregatedUsageRepository.findByCustomerIdAndMetricAndEventDateBetween(
                        any(), any(), any(), any()))
                .thenReturn(java.util.List.of(existing));

        var store = new UsageStore(aggregatedUsageRepository, processedEventRepository, meterRegistry, "processed", "duplicate", "late", 0);
        var result = store.record(event);

        assertThat(result.totalQuantity()).isEqualByComparingTo("2");
        assertThat(meterRegistry.counter("duplicate").count()).isEqualTo(1);
        verify(aggregatedUsageRepository, never()).save(any());
    }

    @Test
    void dropsLateEventsAndIncrementsLateCounter() {
        var eventTime = Instant.now().minusSeconds(7200);
        var event = sampleEvent("evt-late", eventTime);
        when(aggregatedUsageRepository.findByCustomerIdAndMetricAndEventDateBetween(
                        any(), any(), any(), any()))
                .thenReturn(java.util.List.of());

        var store = new UsageStore(aggregatedUsageRepository, processedEventRepository, meterRegistry, "processed", "duplicate", "late", 3600);
        var result = store.record(event);

        assertThat(result).isNotNull();
        assertThat(result.totalQuantity()).isEqualByComparingTo("0");
        assertThat(meterRegistry.counter("late").count()).isEqualTo(1);
        verify(processedEventRepository, never()).save(any());
        verify(aggregatedUsageRepository, never()).save(any());
    }

    @Test
    void aggregatesNewEventAndIncrementsProcessed() {
        var event = sampleEvent("evt-new", Instant.parse("2026-01-01T00:00:00Z"));
        when(aggregatedUsageRepository.findByCustomerIdAndMetricAndEventDateBetween(
                        any(), any(), any(), any()))
                .thenReturn(java.util.List.of());
        when(aggregatedUsageRepository.save(any(AggregatedUsageEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var store = new UsageStore(aggregatedUsageRepository, processedEventRepository, meterRegistry, "processed", "duplicate", "late", 0);
        var result = store.record(event);

        assertThat(result.totalQuantity()).isEqualByComparingTo("1");
        assertThat(meterRegistry.counter("processed").count()).isGreaterThanOrEqualTo(1);
        verify(processedEventRepository).save(any());
        verify(aggregatedUsageRepository).save(any());
    }

    private UsageEvent sampleEvent(String id, Instant time) {
        return new UsageEvent(
                id,
                "cust-1",
                "api_calls",
                BigDecimal.ONE,
                time,
                time,
                "test",
                1);
    }
}
