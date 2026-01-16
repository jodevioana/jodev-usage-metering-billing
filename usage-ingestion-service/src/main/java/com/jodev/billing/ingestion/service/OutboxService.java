package com.jodev.billing.ingestion.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jodev.billing.ingestion.model.UsageEvent;
import com.jodev.billing.ingestion.persistence.OutboxEventEntity;
import com.jodev.billing.ingestion.persistence.OutboxEventRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OutboxService implements OutboxPort {

    private static final Logger log = LoggerFactory.getLogger(OutboxService.class);

    private final OutboxEventRepository repository;
    private final ObjectMapper objectMapper;
    private final Counter pendingCounter;
    private final Counter duplicateCounter;

    public OutboxService(
            OutboxEventRepository repository,
            ObjectMapper objectMapper,
            MeterRegistry meterRegistry,
            @Value("${metrics.usage.outbox}") String pendingMetricName,
            @Value("${metrics.usage.duplicate}") String duplicateMetricName) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.pendingCounter = meterRegistry.counter(pendingMetricName);
        this.duplicateCounter = meterRegistry.counter(duplicateMetricName);
    }

    @Transactional(noRollbackFor = DataIntegrityViolationException.class)
    @Override
    public void enqueue(UsageEvent event) {
        try {
            if (repository.existsByEventId(event.eventId())) {
                log.debug("Duplicate event {} ignored in outbox (pre-check)", event.eventId());
                duplicateCounter.increment();
                return;
            }
            var payload = objectMapper.writeValueAsString(event);
            var entity = new OutboxEventEntity(UUID.randomUUID(), event.eventId(), payload, Instant.now());
            repository.saveAndFlush(entity); // flush to surface constraint violations inside this try/catch
            pendingCounter.increment();
        } catch (DataIntegrityViolationException e) {
            log.debug("Duplicate event {} ignored in outbox", event.eventId());
            duplicateCounter.increment();
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize usage event %s".formatted(event.eventId()), e);
        }
    }

    @Transactional(readOnly = true)
    @Override
    public List<OutboxEventEntity> fetchUnpublished(int batchSize) {
        return repository.fetchBatch(batchSize);
    }

    @Transactional
    @Override
    public void markPublished(OutboxEventEntity entity) {
        entity.setPublishedAt(Instant.now());
        repository.save(entity);
    }
}
