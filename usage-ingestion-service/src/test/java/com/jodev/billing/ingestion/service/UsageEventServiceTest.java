package com.jodev.billing.ingestion.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.jodev.billing.ingestion.model.UsageEvent;
import com.jodev.billing.ingestion.persistence.OutboxEventEntity;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class UsageEventServiceTest {

    @Test
    void enqueuesIntoOutbox() {
        var captured = new AtomicReference<UsageEvent>();
        var outboxService =
                new OutboxPort() {
                    @Override
                    public void enqueue(UsageEvent event) {
                        captured.set(event);
                    }

                    @Override
                    public List<OutboxEventEntity> fetchUnpublished(int batchSize) {
                        return Collections.emptyList();
                    }

                    @Override
                    public void markPublished(com.jodev.billing.ingestion.persistence.OutboxEventEntity entity) {}
                };
        var service = new UsageEventService(outboxService);
        var event =
                new UsageEvent(
                        "evt-1",
                        "cust-1",
                        "api_calls",
                        BigDecimal.ONE,
                        Instant.now(),
                        Instant.now(),
                        "test",
                        1);

        service.ingest(event);

        assertThat(captured.get()).isEqualTo(event);
    }
}
