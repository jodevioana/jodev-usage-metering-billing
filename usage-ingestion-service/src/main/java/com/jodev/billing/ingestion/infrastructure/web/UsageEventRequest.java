package com.jodev.billing.ingestion.infrastructure.web;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Payload accepted by the ingestion API. The ingestion service enriches it with the receivedAt
 * timestamp before publishing.
 */
public record UsageEventRequest(
        @Schema(example = "evt-123") @NotBlank String eventId,
        @Schema(example = "cust-001") @NotBlank String customerId,
        @Schema(example = "api_calls") @NotBlank String metric,
        @Schema(example = "1.0") @NotNull @Positive BigDecimal quantity,
        @Schema(example = "2026-01-16T10:00:00Z") @NotNull Instant eventTime,
        @Schema(example = "api-gateway") @NotBlank String source,
        @Schema(example = "1") @NotNull Integer schemaVersion) {
}
