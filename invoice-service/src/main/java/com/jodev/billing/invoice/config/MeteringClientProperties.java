package com.jodev.billing.invoice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "metering.client")
public record MeteringClientProperties(String baseUrl, String token) {
}
