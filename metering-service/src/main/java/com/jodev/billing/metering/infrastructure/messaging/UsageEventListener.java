package com.jodev.billing.metering.infrastructure.messaging;

import com.jodev.billing.metering.model.UsageEvent;
import com.jodev.billing.metering.service.UsageProcessingService;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
public class UsageEventListener {

    private static final Logger log = LoggerFactory.getLogger(UsageEventListener.class);
    private final UsageProcessingService usageProcessingService;
    private final Counter consumedCounter;

    public UsageEventListener(
            UsageProcessingService usageProcessingService,
            MeterRegistry meterRegistry,
            @Value("${metrics.usage.consumed}") String consumedCounterName) {
        this.usageProcessingService = usageProcessingService;
        this.consumedCounter = meterRegistry.counter(consumedCounterName);
    }

    @KafkaListener(
            topics = "${usage.ingestion.topic}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "usageKafkaListenerContainerFactory")
    public void handle(@Payload UsageEvent event) {
        var aggregate = usageProcessingService.process(event);
        consumedCounter.increment();
        log.debug(
                "Aggregated usage for customer={} metric={} day={} total={}",
                aggregate.customerId(),
                aggregate.metric(),
                aggregate.eventDate(),
                aggregate.totalQuantity());
    }
}
