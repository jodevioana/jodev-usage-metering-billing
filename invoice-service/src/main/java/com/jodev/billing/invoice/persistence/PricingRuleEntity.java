package com.jodev.billing.invoice.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "pricing_rule")
@IdClass(PricingRuleEntity.PricingRuleId.class)
public class PricingRuleEntity {

    @Id
    @Column(name = "pricing_version", nullable = false)
    private String pricingVersion;

    @Id
    @Column(name = "metric", nullable = false)
    private String metric;

    @Column(name = "price_per_unit", nullable = false)
    private BigDecimal pricePerUnit;

    @Column(name = "currency", nullable = false)
    private String currency;

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    protected PricingRuleEntity() {}

    public PricingRuleEntity(
            String pricingVersion,
            String metric,
            BigDecimal pricePerUnit,
            String currency,
            LocalDate effectiveFrom) {
        this.pricingVersion = pricingVersion;
        this.metric = metric;
        this.pricePerUnit = pricePerUnit;
        this.currency = currency;
        this.effectiveFrom = effectiveFrom;
    }

    public String getPricingVersion() {
        return pricingVersion;
    }

    public String getMetric() {
        return metric;
    }

    public BigDecimal getPricePerUnit() {
        return pricePerUnit;
    }

    public String getCurrency() {
        return currency;
    }

    public LocalDate getEffectiveFrom() {
        return effectiveFrom;
    }

    public static class PricingRuleId implements Serializable {
        private String pricingVersion;
        private String metric;

        public PricingRuleId() {}

        public PricingRuleId(String pricingVersion, String metric) {
            this.pricingVersion = pricingVersion;
            this.metric = metric;
        }
    }
}
