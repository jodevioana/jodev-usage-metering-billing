package com.jodev.billing.ingestion.service;

import com.jodev.billing.ingestion.model.UsageEvent;

/**
 * Abstraction for publishing usage events, allowing swap in tests.
 */
public interface UsagePublisher {
    void publish(UsageEvent event);
}
