package com.jodev.billing.metering.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record AggregatedUsage(
        @Schema(example = "cust-001") @NotBlank String customerId,
        @Schema(example = "api_calls") @NotBlank String metric,
        @Schema(example = "2026-01-16") @NotNull LocalDate eventDate,
        @Schema(example = "3") @NotNull @PositiveOrZero BigDecimal totalQuantity,
        @Schema(example = "2026-01-16T10:00:00Z") @NotNull Instant windowStart,
        @Schema(example = "2026-01-16T10:02:00Z") @NotNull Instant windowEnd,
        @Schema(example = "2026-01-16T10:02:00Z") Instant lastEventAt) {
}
