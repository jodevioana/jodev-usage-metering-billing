package com.jodev.billing.metering.service;

import com.jodev.billing.metering.model.AggregatedUsage;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class AggregationService {

    private final UsageStore usageStore;

    public AggregationService(UsageStore usageStore) {
        this.usageStore = usageStore;
    }

    public List<AggregatedUsage> getAggregates(String customerId, LocalDate from, LocalDate to) {
        return usageStore.findByCustomer(customerId, from, to);
    }
}
