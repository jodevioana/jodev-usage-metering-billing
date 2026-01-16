package com.jodev.billing.metering.service;

import com.jodev.billing.metering.model.AggregatedUsage;
import com.jodev.billing.metering.model.UsageEvent;
import com.jodev.billing.metering.persistence.AggregatedUsageEntity;
import com.jodev.billing.metering.persistence.AggregatedUsageRepository;
import com.jodev.billing.metering.persistence.ProcessedEventEntity;
import com.jodev.billing.metering.persistence.ProcessedEventRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsageStore {

    private static final Logger log = LoggerFactory.getLogger(UsageStore.class);

    private final AggregatedUsageRepository aggregatedUsageRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final Counter processedCounter;
    private final Counter duplicateCounter;
    private final Counter lateCounter;
    private final Duration maxLateness;

    public UsageStore(
            AggregatedUsageRepository aggregatedUsageRepository,
            ProcessedEventRepository processedEventRepository,
            MeterRegistry meterRegistry,
            @Value("${metrics.usage.processed}") String processedCounterName,
            @Value("${metrics.usage.duplicate}") String duplicateCounterName,
            @Value("${metrics.usage.late}") String lateCounterName,
            @Value("${usage.ingestion.max-lateness-seconds:0}") long maxLatenessSeconds) {
        this.aggregatedUsageRepository = aggregatedUsageRepository;
        this.processedEventRepository = processedEventRepository;
        this.processedCounter = meterRegistry.counter(processedCounterName);
        this.duplicateCounter = meterRegistry.counter(duplicateCounterName);
        this.lateCounter = meterRegistry.counter(lateCounterName);
        this.maxLateness = Duration.ofSeconds(maxLatenessSeconds);
    }

    @Transactional
    public AggregatedUsage record(UsageEvent event) {
        var eventDate = LocalDate.ofInstant(event.eventTime(), ZoneOffset.UTC);

        if (isLate(event)) {
            lateCounter.increment();
            log.debug("Handling late event {} for customer {}", event.eventId(), event.customerId());
            return findAggregateOrCreate(event, eventDate);
        }

        if (processedEventRepository.existsById(event.eventId())) {
            duplicateCounter.increment();
            return findAggregateOrCreate(event, eventDate);
        }

        var processed =
                new ProcessedEventEntity(
                        event.eventId(), event.customerId(), event.metric(), Instant.now());
        try {
            processedEventRepository.save(processed);
        } catch (DataIntegrityViolationException e) {
            duplicateCounter.increment();
            return findAggregateOrCreate(event, eventDate);
        }

        var updated = upsertAggregate(event, eventDate);
        processedCounter.increment();
        return toModel(updated);
    }

    public List<AggregatedUsage> findByCustomer(String customerId, LocalDate from, LocalDate to) {
        return aggregatedUsageRepository
                .findByCustomerIdAndEventDateBetween(customerId, from, to)
                .stream()
                .map(this::toModel)
                .toList();
    }

    private AggregatedUsageEntity upsertAggregate(UsageEvent event, LocalDate eventDate) {
        var entity =
                aggregatedUsageRepository
                        .findByCustomerIdAndMetricAndEventDateBetween(
                                event.customerId(), event.metric(), eventDate, eventDate)
                        .stream()
                        .findFirst()
                        .orElseGet(() -> createInitialAggregate(event, eventDate));

        var updatedQuantity = entity.getTotalQuantity().add(event.quantity());
        var windowStart =
                entity.getWindowStart().isBefore(event.eventTime())
                        ? entity.getWindowStart()
                        : event.eventTime();
        var windowEnd =
                entity.getWindowEnd().isAfter(event.eventTime())
                        ? entity.getWindowEnd()
                        : event.eventTime();

        entity.setTotalQuantity(updatedQuantity);
        entity.setEventDate(eventDate);
        entity.setWindowStart(windowStart);
        entity.setWindowEnd(windowEnd);
        entity.setLastEventAt(event.eventTime());

        var saved = aggregatedUsageRepository.save(entity);
        log.debug(
                "Updated aggregate customer={} metric={} total={}",
                saved.getCustomerId(),
                saved.getMetric(),
                saved.getTotalQuantity());
        return saved;
    }

    private AggregatedUsageEntity createInitialAggregate(UsageEvent event, LocalDate eventDate) {
        AggregatedUsageEntity initial =
                new AggregatedUsageEntity(
                        key(event.customerId(), event.metric(), eventDate),
                        event.customerId(),
                        event.metric(),
                        eventDate,
                        BigDecimal.ZERO,
                        event.eventTime(),
                        event.eventTime(),
                        event.eventTime());
        return initial;
    }

    private AggregatedUsage toModel(AggregatedUsageEntity entity) {
        return new AggregatedUsage(
                entity.getCustomerId(),
                entity.getMetric(),
                entity.getEventDate(),
                entity.getTotalQuantity(),
                entity.getWindowStart(),
                entity.getWindowEnd(),
                entity.getLastEventAt());
    }

    private AggregatedUsage findAggregateOrCreate(UsageEvent event, LocalDate eventDate) {
        return aggregatedUsageRepository
                .findByCustomerIdAndMetricAndEventDateBetween(
                        event.customerId(), event.metric(), eventDate, eventDate)
                .stream()
                .findFirst()
                .map(this::toModel)
                .orElseGet(() -> toModel(createInitialAggregate(event, eventDate)));
    }

    private String key(String customerId, String metric, LocalDate eventDate) {
        return customerId + "|" + metric + "|" + eventDate;
    }

    private boolean isLate(UsageEvent event) {
        if (maxLateness.isZero()) {
            return false;
        }
        var cutoff = Instant.now().minus(maxLateness);
        return event.eventTime().isBefore(cutoff);
    }
}
