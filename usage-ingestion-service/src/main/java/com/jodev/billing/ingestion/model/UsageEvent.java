package com.jodev.billing.ingestion.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Canonical usage event used internally by ingestion, metering, and reprocessing flows.
 */
public record UsageEvent(
        @Schema(example = "evt-123") @NotBlank String eventId,
        @Schema(example = "cust-001") @NotBlank String customerId,
        @Schema(example = "api_calls") @NotBlank String metric,
        @Schema(example = "1.0") @NotNull @Positive BigDecimal quantity,
        @Schema(example = "2026-01-16T10:00:00Z") @NotNull Instant eventTime,
        @Schema(example = "2026-01-16T10:00:01Z", description = "Set by ingestion service")
                Instant receivedAt,
        @Schema(example = "api-gateway") @NotBlank String source,
        @Schema(example = "1") @NotNull Integer schemaVersion) {
}
