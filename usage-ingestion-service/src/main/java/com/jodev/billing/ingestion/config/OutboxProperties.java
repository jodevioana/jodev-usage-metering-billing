package com.jodev.billing.ingestion.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "outbox.publisher")
public record OutboxProperties(long pollIntervalMs, int batchSize) {
    public OutboxProperties {
        if (batchSize <= 0) {
            batchSize = 50;
        }
        if (pollIntervalMs <= 0) {
            pollIntervalMs = 1000;
        }
    }
}
