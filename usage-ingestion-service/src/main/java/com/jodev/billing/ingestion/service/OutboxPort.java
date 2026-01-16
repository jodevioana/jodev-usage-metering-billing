package com.jodev.billing.ingestion.service;

import com.jodev.billing.ingestion.model.UsageEvent;
import com.jodev.billing.ingestion.persistence.OutboxEventEntity;
import java.util.List;

/**
 * Port for persisting and retrieving outbox events.
 */
public interface OutboxPort {
    void enqueue(UsageEvent event);

    List<OutboxEventEntity> fetchUnpublished(int batchSize);

    void markPublished(OutboxEventEntity entity);
}
