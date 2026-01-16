package com.jodev.billing.ingestion.infrastructure.kafka;

import com.jodev.billing.ingestion.model.UsageEvent;
import com.jodev.billing.ingestion.config.IngestionProperties;
import com.jodev.billing.ingestion.service.UsagePublisher;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class KafkaUsageEventPublisher implements UsagePublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaUsageEventPublisher.class);

    private final KafkaTemplate<String, UsageEvent> kafkaTemplate;
    private final IngestionProperties properties;
    private final Counter publishedCounter;

    public KafkaUsageEventPublisher(
            KafkaTemplate<String, UsageEvent> kafkaTemplate,
            IngestionProperties properties,
            MeterRegistry meterRegistry,
            @Value("${metrics.usage.published}") String publishedCounterName) {
        this.kafkaTemplate = kafkaTemplate;
        this.properties = properties;
        this.publishedCounter = meterRegistry.counter(publishedCounterName, "topic", properties.topic());
    }

    @Override
    public void publish(UsageEvent event) {
        kafkaTemplate
                .send(properties.topic(), event.customerId(), event)
                .whenComplete(
                        (result, ex) -> {
                            if (ex != null) {
                                log.error("Failed to publish event {}", event.eventId(), ex);
                            } else {
                                log.debug(
                                        "Published event {} to partition {}",
                                        event.eventId(),
                                        result.getRecordMetadata().partition());
                                publishedCounter.increment();
                            }
                        });
    }
}
