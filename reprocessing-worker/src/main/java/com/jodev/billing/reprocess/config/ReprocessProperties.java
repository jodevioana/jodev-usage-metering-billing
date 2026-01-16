package com.jodev.billing.reprocess.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "reprocess")
public record ReprocessProperties(
        String targetTopic, String sourceTopic, boolean enablePublishing, int replayMaxEmptyPolls) {}
