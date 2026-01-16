package com.jodev.billing.ingestion.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "security.basic")
public record SecurityProperties(String username, String password) {}
