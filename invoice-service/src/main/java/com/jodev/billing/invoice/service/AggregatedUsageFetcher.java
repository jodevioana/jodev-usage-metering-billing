package com.jodev.billing.invoice.service;

import com.jodev.billing.invoice.model.AggregatedUsage;
import java.time.LocalDate;
import java.util.List;

public interface AggregatedUsageFetcher {
    List<AggregatedUsage> fetchAggregates(String customerId, LocalDate from, LocalDate to);
}
