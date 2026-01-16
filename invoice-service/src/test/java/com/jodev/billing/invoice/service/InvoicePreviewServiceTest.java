package com.jodev.billing.invoice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.jodev.billing.invoice.model.AggregatedUsage;
import com.jodev.billing.invoice.config.PricingConfigProperties;
import com.jodev.billing.invoice.persistence.PricingRuleJpaRepository;
import com.jodev.billing.invoice.service.pricing.PricingService;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class InvoicePreviewServiceTest {

    @Test
    void buildsInvoiceFromAggregatesAndPricing() {
        var meteringClient = new StubAggregatedUsageFetcher();
        var pricingRepo = mock(PricingRuleJpaRepository.class);
        var pricingService = new PricingService(pricingRepo);
        var props = new PricingConfigProperties();
        props.setDefaultVersion("pricing_v1");
        var meterRegistry = new SimpleMeterRegistry();

        meteringClient.aggregates.add(
                new AggregatedUsage(
                        "cust-1",
                        "api_calls",
                        LocalDate.parse("2026-01-07"),
                        new BigDecimal("3"),
                        Instant.parse("2026-01-07T10:00:00Z"),
                        Instant.parse("2026-01-07T10:00:00Z"),
                        Instant.parse("2026-01-07T10:00:00Z")));
        when(pricingRepo.findByPricingVersionAndMetric("pricing_v1", "api_calls"))
                .thenReturn(
                        java.util.Optional.of(
                                new com.jodev.billing.invoice.persistence.PricingRuleEntity(
                                        "pricing_v1",
                                        "api_calls",
                                        new BigDecimal("0.10"),
                                        "EUR",
                                        LocalDate.EPOCH)));

        var service =
                new InvoicePreviewService(
                        meteringClient, pricingService, props, meterRegistry, "invoice.preview");

        var preview = service.generatePreview("cust-1", null, LocalDate.EPOCH, LocalDate.of(3000, 1, 1));

        assertThat(preview.customerId()).isEqualTo("cust-1");
        assertThat(preview.pricingVersion()).isEqualTo("pricing_v1");
        assertThat(preview.totalAmount()).isEqualByComparingTo("0.30");
        assertThat(preview.lineItems()).hasSize(1);
        assertThat(meterRegistry.counter("invoice.preview").count()).isEqualTo(1);
    }

    @Test
    void failsWhenPricingMissing() {
        var meteringClient = new StubAggregatedUsageFetcher();
        var pricingRepo = mock(PricingRuleJpaRepository.class);
        var pricingService = new PricingService(pricingRepo);
        var props = new PricingConfigProperties();
        props.setDefaultVersion("pricing_v1");
        var meterRegistry = new SimpleMeterRegistry();

        meteringClient.aggregates.add(
                new AggregatedUsage(
                        "cust-1",
                        "unknown_metric",
                        LocalDate.parse("2026-01-07"),
                        new BigDecimal("3"),
                        Instant.parse("2026-01-07T10:00:00Z"),
                        Instant.parse("2026-01-07T10:00:00Z"),
                        Instant.parse("2026-01-07T10:00:00Z")));
        when(pricingRepo.findByPricingVersionAndMetric("pricing_v1", "unknown_metric"))
                .thenReturn(java.util.Optional.empty());

        var service =
                new InvoicePreviewService(
                        meteringClient, pricingService, props, meterRegistry, "invoice.preview");

        assertThatThrownBy(
                        () ->
                                service.generatePreview(
                                        "cust-1", null, LocalDate.EPOCH, LocalDate.of(3000, 1, 1)))
                .isInstanceOf(ResponseStatusException.class);
    }

    private static class StubAggregatedUsageFetcher implements AggregatedUsageFetcher {
        final List<AggregatedUsage> aggregates = new ArrayList<>();

        @Override
        public List<AggregatedUsage> fetchAggregates(String customerId, LocalDate from, LocalDate to) {
            return aggregates;
        }
    }
}
