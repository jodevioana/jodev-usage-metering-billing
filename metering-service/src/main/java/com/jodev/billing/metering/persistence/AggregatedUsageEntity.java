package com.jodev.billing.metering.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "aggregated_usage")
public class AggregatedUsageEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private String id;

    @Column(name = "customer_id", nullable = false)
    private String customerId;

    @Column(name = "metric", nullable = false)
    private String metric;

    @Column(name = "event_date", nullable = false)
    private LocalDate eventDate;

    @Column(name = "total_quantity", nullable = false)
    private BigDecimal totalQuantity;

    @Column(name = "window_start", nullable = false)
    private Instant windowStart;

    @Column(name = "window_end", nullable = false)
    private Instant windowEnd;

    @Column(name = "last_event_at")
    private Instant lastEventAt;

    protected AggregatedUsageEntity() {}

    public AggregatedUsageEntity(
            String id,
            String customerId,
            String metric,
            LocalDate eventDate,
            BigDecimal totalQuantity,
            Instant windowStart,
            Instant windowEnd,
            Instant lastEventAt) {
        this.id = id;
        this.customerId = customerId;
        this.metric = metric;
        this.eventDate = eventDate;
        this.totalQuantity = totalQuantity;
        this.windowStart = windowStart;
        this.windowEnd = windowEnd;
        this.lastEventAt = lastEventAt;
    }

    public String getId() {
        return id;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getMetric() {
        return metric;
    }

    public LocalDate getEventDate() {
        return eventDate;
    }

    public BigDecimal getTotalQuantity() {
        return totalQuantity;
    }

    public Instant getWindowStart() {
        return windowStart;
    }

    public Instant getWindowEnd() {
        return windowEnd;
    }

    public Instant getLastEventAt() {
        return lastEventAt;
    }

    public void setTotalQuantity(BigDecimal totalQuantity) {
        this.totalQuantity = totalQuantity;
    }

    public void setEventDate(LocalDate eventDate) {
        this.eventDate = eventDate;
    }

    public void setWindowStart(Instant windowStart) {
        this.windowStart = windowStart;
    }

    public void setWindowEnd(Instant windowEnd) {
        this.windowEnd = windowEnd;
    }

    public void setLastEventAt(Instant lastEventAt) {
        this.lastEventAt = lastEventAt;
    }
}
