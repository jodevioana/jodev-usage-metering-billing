package com.jodev.billing.invoice.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDate;

public record PricingRule(
        @NotBlank String pricingVersion,
        @NotBlank String metric,
        @NotNull @PositiveOrZero BigDecimal pricePerUnit,
        @NotBlank String currency,
        @NotNull LocalDate effectiveFrom) {
}
