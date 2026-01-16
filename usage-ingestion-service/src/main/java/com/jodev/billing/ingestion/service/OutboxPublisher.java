package com.jodev.billing.ingestion.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jodev.billing.ingestion.model.UsageEvent;
import com.jodev.billing.ingestion.config.OutboxProperties;
import com.jodev.billing.ingestion.persistence.OutboxEventEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

    private final OutboxPort outboxService;
    private final UsagePublisher publisher;
    private final ObjectMapper objectMapper;
    private final int batchSize;

    public OutboxPublisher(
            OutboxPort outboxService,
            UsagePublisher publisher,
            ObjectMapper objectMapper,
            OutboxProperties properties) {
        this.outboxService = outboxService;
        this.publisher = publisher;
        this.objectMapper = objectMapper;
        this.batchSize = properties.batchSize();
    }

    @Scheduled(fixedDelayString = "${outbox.publisher.poll-interval-ms:1000}")
    public void publishPending() {
        var pending = outboxService.fetchUnpublished(batchSize);
        for (OutboxEventEntity entity : pending) {
            try {
                var event = objectMapper.readValue(entity.getPayload(), UsageEvent.class);
                publisher.publish(event);
                outboxService.markPublished(entity);
            } catch (Exception ex) {
                log.warn("Failed to publish outbox event {}: {}", entity.getEventId(), ex.getMessage());
            }
        }
    }
}
