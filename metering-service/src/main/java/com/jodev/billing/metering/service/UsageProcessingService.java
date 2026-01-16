package com.jodev.billing.metering.service;

import com.jodev.billing.metering.model.AggregatedUsage;
import com.jodev.billing.metering.model.UsageEvent;
import org.springframework.stereotype.Service;

@Service
public class UsageProcessingService {

    private final UsageStore usageStore;

    public UsageProcessingService(UsageStore usageStore) {
        this.usageStore = usageStore;
    }

    public AggregatedUsage process(UsageEvent event) {
        return usageStore.record(event);
    }
}
