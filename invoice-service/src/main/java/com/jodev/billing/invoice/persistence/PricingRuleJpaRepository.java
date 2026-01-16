package com.jodev.billing.invoice.persistence;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PricingRuleJpaRepository
        extends JpaRepository<PricingRuleEntity, PricingRuleEntity.PricingRuleId> {
    Optional<PricingRuleEntity> findByPricingVersionAndMetric(String pricingVersion, String metric);
}
