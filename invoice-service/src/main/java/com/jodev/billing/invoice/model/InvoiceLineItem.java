package com.jodev.billing.invoice.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

public record InvoiceLineItem(
        @Schema(example = "api_calls") @NotBlank String metric,
        @Schema(example = "3") @NotNull @PositiveOrZero BigDecimal quantity,
        @Schema(example = "0.0001") @NotNull @PositiveOrZero BigDecimal pricePerUnit,
        @Schema(example = "0.0003") @NotNull @PositiveOrZero BigDecimal cost) {
}
