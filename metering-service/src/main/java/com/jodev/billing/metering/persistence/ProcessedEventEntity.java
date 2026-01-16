package com.jodev.billing.metering.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "processed_events")
public class ProcessedEventEntity {

    @Id
    @Column(name = "event_id", nullable = false, updatable = false, length = 200)
    private String eventId;

    @Column(name = "customer_id", nullable = false)
    private String customerId;

    @Column(name = "metric", nullable = false)
    private String metric;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt;

    protected ProcessedEventEntity() {}

    public ProcessedEventEntity(String eventId, String customerId, String metric, Instant processedAt) {
        this.eventId = eventId;
        this.customerId = customerId;
        this.metric = metric;
        this.processedAt = processedAt;
    }

    public String getEventId() {
        return eventId;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getMetric() {
        return metric;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }
}
