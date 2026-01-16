package com.jodev.billing.reprocess.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.jodev.billing.reprocess.model.UsageEvent;
import com.jodev.billing.reprocess.config.ReprocessProperties;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReprocessServiceTest {

    @Test
    void publishesWhenEnabled() {
        var publisher = new StubPublisher();
        var props = new ReprocessProperties("usage-events", "usage-events", true, 1);
        var registry = new SimpleMeterRegistry();
        var service = new ReprocessService(publisher, props, registry, "metrics.republish");
        var event =
                new UsageEvent(
                        "evt-1",
                        "cust-1",
                        "api_calls",
                        BigDecimal.ONE,
                        Instant.now(),
                        Instant.now(),
                        "reprocess",
                        1);

        service.publish(List.of(event));

        assertThat(publisher.published).containsExactly(event);
        var counter =
                registry.find("metrics.republish")
                        .tags("targetTopic", "usage-events")
                        .counter();
        assertThat(counter).isNotNull();
        assertThat(counter.count()).isEqualTo(1);
    }

    @Test
    void skipsWhenDisabled() {
        var publisher = new StubPublisher();
        var props = new ReprocessProperties("usage-events", "usage-events", false, 1);
        var registry = new SimpleMeterRegistry();
        var service = new ReprocessService(publisher, props, registry, "metrics.republish");
        var event =
                new UsageEvent(
                        "evt-1",
                        "cust-1",
                        "api_calls",
                        BigDecimal.ONE,
                        Instant.now(),
                        Instant.now(),
                        "reprocess",
                        1);

        service.publish(List.of(event));

        assertThat(publisher.published).isEmpty();
        var counter =
                registry.find("metrics.republish")
                        .tags("targetTopic", "usage-events")
                        .counter();
        assertThat(counter == null ? 0.0 : counter.count()).isEqualTo(0);
    }

    private static class StubPublisher implements UsageEventRepublisher {
        List<UsageEvent> published = new java.util.ArrayList<>();

        @Override
        public void publish(UsageEvent event) {
            published.add(event);
        }
    }
}
