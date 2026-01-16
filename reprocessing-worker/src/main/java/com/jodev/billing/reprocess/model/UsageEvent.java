package com.jodev.billing.reprocess.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.Instant;

public record UsageEvent(
        @NotBlank String eventId,
        @NotBlank String customerId,
        @NotBlank String metric,
        @NotNull @Positive BigDecimal quantity,
        @NotNull Instant eventTime,
        Instant receivedAt,
        @NotBlank String source,
        @NotNull Integer schemaVersion) {
}
