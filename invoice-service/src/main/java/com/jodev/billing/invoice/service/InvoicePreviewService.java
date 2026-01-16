package com.jodev.billing.invoice.service;

import com.jodev.billing.invoice.model.InvoiceLineItem;
import com.jodev.billing.invoice.model.InvoicePreview;
import com.jodev.billing.invoice.config.PricingConfigProperties;
import com.jodev.billing.invoice.service.pricing.PricingService;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class InvoicePreviewService {

    private final AggregatedUsageFetcher aggregatedUsageClient;
    private final PricingService pricingService;
    private final PricingConfigProperties pricingProperties;
    private final Counter previewCounter;

    public InvoicePreviewService(
            AggregatedUsageFetcher aggregatedUsageClient,
            PricingService pricingService,
            PricingConfigProperties pricingProperties,
            MeterRegistry meterRegistry,
            @Value("${metrics.invoice.preview}") String previewCounterName) {
        this.aggregatedUsageClient = aggregatedUsageClient;
        this.pricingService = pricingService;
        this.pricingProperties = pricingProperties;
        this.previewCounter = meterRegistry.counter(previewCounterName);
    }

    public InvoicePreview generatePreview(
            String customerId, String requestedPricingVersion, LocalDate from, LocalDate to) {
        var pricingVersion = resolvePricingVersion(customerId, requestedPricingVersion);
        var aggregates = aggregatedUsageClient.fetchAggregates(customerId, from, to);
        if (aggregates.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "No usage found for customer %s".formatted(customerId));
        }

        var lineItems = new ArrayList<InvoiceLineItem>();
        String currency = null;
        var total = BigDecimal.ZERO;
        for (var aggregate : aggregates) {
            var pricingRule =
                    pricingService
                            .findByVersionAndMetric(pricingVersion, aggregate.metric())
                            .orElseThrow(
                                    () ->
                                            new ResponseStatusException(
                                                    HttpStatus.BAD_REQUEST,
                                                    "Missing pricing for metric %s".formatted(
                                                            aggregate.metric())));
            currency = currency == null ? pricingRule.currency() : currency;
            if (!currency.equals(pricingRule.currency())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Mixed currencies not supported in preview");
            }
            var cost = aggregate.totalQuantity().multiply(pricingRule.pricePerUnit());
            lineItems.add(
                    new InvoiceLineItem(
                            aggregate.metric(),
                            aggregate.totalQuantity(),
                            pricingRule.pricePerUnit(),
                            cost));
            total = total.add(cost);
        }

        previewCounter.increment();

        return new InvoicePreview(
                customerId, pricingVersion, Instant.now(), lineItems, total, currency);
    }

    private String resolvePricingVersion(String customerId, String requested) {
        var selection =
                switch (requested) {
                    case null -> new DefaultVersion(customerId);
                    case String s when s.isBlank() || "auto".equalsIgnoreCase(s) -> new DefaultVersion(customerId);
                    default -> new ExplicitVersion(requested);
                };

        return switch (selection) {
            case DefaultVersion ignored ->
                    pricingProperties.getOverrides().getOrDefault(
                            customerId, pricingProperties.getDefaultVersion());
            case ExplicitVersion explicit -> explicit.value();
        };
    }

    private sealed interface PricingVersionSelection permits DefaultVersion, ExplicitVersion {}

    private record DefaultVersion(String customerId) implements PricingVersionSelection {}

    private record ExplicitVersion(String value) implements PricingVersionSelection {
        ExplicitVersion {
            if (value == null || value.isBlank()) {
                throw new IllegalArgumentException("Explicit pricing version must be non-blank");
            }
        }
    }
}
