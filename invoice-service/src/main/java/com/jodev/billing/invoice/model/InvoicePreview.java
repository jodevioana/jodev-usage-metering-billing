package com.jodev.billing.invoice.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record InvoicePreview(
        @Schema(example = "cust-001") @NotBlank String customerId,
        @Schema(example = "pricing_v1") @NotBlank String pricingVersion,
        @Schema(example = "2026-01-16T10:05:00Z") @NotNull Instant generatedAt,
        @NotNull List<InvoiceLineItem> lineItems,
        @Schema(example = "0.0003") @NotNull @PositiveOrZero BigDecimal totalAmount,
        @Schema(example = "EUR") String currency) {
}
