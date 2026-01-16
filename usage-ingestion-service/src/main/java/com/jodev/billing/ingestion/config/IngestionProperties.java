package com.jodev.billing.ingestion.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "usage.ingestion")
public record IngestionProperties(String topic) {
}
