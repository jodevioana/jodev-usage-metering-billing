package com.jodev.billing.invoice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.jodev.billing.invoice.model.AggregatedUsage;
import com.jodev.billing.invoice.persistence.PricingRuleEntity;
import com.jodev.billing.invoice.persistence.PricingRuleJpaRepository;
import com.jodev.billing.invoice.service.pricing.PricingService;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(
        properties = {
            "spring.datasource.url=jdbc:h2:mem:invoice;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
            "spring.datasource.driverClassName=org.h2.Driver",
            "spring.jpa.hibernate.ddl-auto=update",
            "spring.flyway.enabled=false"
        })
@ActiveProfiles("test")
class InvoicePreviewServiceIntegrationTest {

    @Autowired private InvoicePreviewService invoicePreviewService;
    @Autowired private PricingRuleJpaRepository pricingRuleJpaRepository;

    @MockBean private AggregatedUsageFetcher meteringRestClient;
    @Autowired private PricingService pricingService;

    @BeforeEach
    void setupPricing() {
        pricingRuleJpaRepository.deleteAll();
        pricingRuleJpaRepository.save(
                new PricingRuleEntity(
                        "pricing_v1",
                        "api_calls",
                        new BigDecimal("0.10"),
                        "EUR",
                        LocalDate.parse("2026-01-01")));
    }

    @Test
    void generatesInvoiceUsingDatabasePricing() {
        var aggregates =
                List.of(
                        new AggregatedUsage(
                                "cust-int",
                                "api_calls",
                                LocalDate.parse("2026-01-07"),
                                new BigDecimal("5"),
                                Instant.parse("2026-01-07T10:00:00Z"),
                                Instant.parse("2026-01-07T10:00:00Z"),
                                Instant.parse("2026-01-07T10:00:00Z")));
        when(meteringRestClient.fetchAggregates(
                        "cust-int", LocalDate.EPOCH, LocalDate.of(3000, 1, 1)))
                .thenReturn(aggregates);

        var preview =
                invoicePreviewService.generatePreview(
                        "cust-int", null, LocalDate.EPOCH, LocalDate.of(3000, 1, 1));

        assertThat(preview.totalAmount()).isEqualByComparingTo("0.50");
        assertThat(preview.lineItems()).hasSize(1);
        assertThat(preview.currency()).isEqualTo("EUR");
    }
}
