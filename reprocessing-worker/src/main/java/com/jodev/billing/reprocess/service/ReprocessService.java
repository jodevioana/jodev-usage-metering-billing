package com.jodev.billing.reprocess.service;

import com.jodev.billing.reprocess.model.UsageEvent;
import com.jodev.billing.reprocess.config.ReprocessProperties;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class ReprocessService {

    private final UsageEventRepublisher publisher;
    private final ReprocessProperties properties;
    private final Counter publishedCounter;

    public ReprocessService(
            UsageEventRepublisher publisher,
            ReprocessProperties properties,
            MeterRegistry meterRegistry,
            @Value("${metrics.usage.republished}") String metricName) {
        this.publisher = publisher;
        this.properties = properties;
        this.publishedCounter = meterRegistry.counter(metricName, "targetTopic", properties.targetTopic());
    }

    public void publish(List<UsageEvent> events) {
        if (!properties.enablePublishing()) {
            return;
        }
        events.forEach(
                event -> {
                    publisher.publish(event);
                    publishedCounter.increment();
                });
    }
}
