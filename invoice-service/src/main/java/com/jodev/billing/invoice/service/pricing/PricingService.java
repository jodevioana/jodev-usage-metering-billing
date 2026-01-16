package com.jodev.billing.invoice.service.pricing;

import com.jodev.billing.invoice.model.PricingRule;
import com.jodev.billing.invoice.persistence.PricingRuleEntity;
import com.jodev.billing.invoice.persistence.PricingRuleJpaRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class PricingService {

    private final PricingRuleJpaRepository repository;

    public PricingService(PricingRuleJpaRepository repository) {
        this.repository = repository;
    }

    public Optional<PricingRule> findByVersionAndMetric(String pricingVersion, String metric) {
        return repository.findByPricingVersionAndMetric(pricingVersion, metric).map(this::toModel);
    }

    private PricingRule toModel(PricingRuleEntity entity) {
        return new PricingRule(
                entity.getPricingVersion(),
                entity.getMetric(),
                entity.getPricePerUnit(),
                entity.getCurrency(),
                entity.getEffectiveFrom());
    }
}
