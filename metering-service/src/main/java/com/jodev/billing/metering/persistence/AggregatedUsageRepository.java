package com.jodev.billing.metering.persistence;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AggregatedUsageRepository extends JpaRepository<AggregatedUsageEntity, String> {
    List<AggregatedUsageEntity> findByCustomerIdAndEventDateBetween(
            String customerId, LocalDate from, LocalDate to);

    List<AggregatedUsageEntity> findByCustomerIdAndMetricAndEventDateBetween(
            String customerId, String metric, LocalDate from, LocalDate to);
}
