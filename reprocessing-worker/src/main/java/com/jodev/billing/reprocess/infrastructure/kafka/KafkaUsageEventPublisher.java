package com.jodev.billing.reprocess.infrastructure.kafka;

import com.jodev.billing.reprocess.model.UsageEvent;
import com.jodev.billing.reprocess.config.ReprocessProperties;
import com.jodev.billing.reprocess.service.UsageEventRepublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class KafkaUsageEventPublisher implements UsageEventRepublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaUsageEventPublisher.class);

    private final KafkaTemplate<String, UsageEvent> kafkaTemplate;
    private final ReprocessProperties properties;

    public KafkaUsageEventPublisher(KafkaTemplate<String, UsageEvent> kafkaTemplate, ReprocessProperties properties) {
        this.kafkaTemplate = kafkaTemplate;
        this.properties = properties;
    }

    public void publish(UsageEvent event) {
        kafkaTemplate.send(properties.targetTopic(), event.customerId(), event)
                .whenComplete(
                        (result, ex) -> {
                            if (ex != null) {
                                log.error("Failed to republish event {}", event.eventId(), ex);
                            } else {
                                log.debug("Republished event {} to topic {}", event.eventId(), properties.targetTopic());
                            }
                        });
    }
}
