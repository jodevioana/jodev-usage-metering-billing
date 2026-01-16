package com.jodev.billing.ingestion.service;

import com.jodev.billing.ingestion.model.UsageEvent;
import org.springframework.stereotype.Service;

/**
 * Application service handling incoming usage events and enqueuing into the outbox.
 */
@Service
public class UsageEventService {

    private final OutboxPort outboxService;

    public UsageEventService(OutboxPort outboxService) {
        this.outboxService = outboxService;
    }

    public void ingest(UsageEvent event) {
        outboxService.enqueue(event);
    }
}
