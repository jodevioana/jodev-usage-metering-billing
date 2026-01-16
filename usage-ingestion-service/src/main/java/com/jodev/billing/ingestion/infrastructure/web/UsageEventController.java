package com.jodev.billing.ingestion.infrastructure.web;

import com.jodev.billing.ingestion.model.UsageEvent;
import com.jodev.billing.ingestion.service.UsageEventService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/usage-events")
public class UsageEventController {

    private static final Logger log = LoggerFactory.getLogger(UsageEventController.class);
    private final UsageEventService usageEventService;

    public UsageEventController(UsageEventService usageEventService) {
        this.usageEventService = usageEventService;
    }

    @PostMapping
    @Operation(
            summary = "Ingest a usage event",
            description = "Accepts a single usage event and enqueues it for publishing.",
            requestBody =
                    @io.swagger.v3.oas.annotations.parameters.RequestBody(
                            required = true,
                            content =
                                    @Content(
                                            schema =
                                                    @Schema(
                                                            implementation =
                                                                    UsageEventRequest.class))),
            responses = {
                @ApiResponse(responseCode = "202", description = "Accepted for processing"),
                @ApiResponse(
                        responseCode = "400",
                        description = "Validation error",
                        content =
                                @Content(
                                        mediaType = "application/json",
                                        schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class))),
                @ApiResponse(
                        responseCode = "401",
                        description = "Unauthorized",
                        content = @Content)
            })
    public ResponseEntity<Void> ingest(@Valid @RequestBody UsageEventRequest request) {
        var receivedAt = Instant.now();
        var sanitized =
                new UsageEvent(
                        request.eventId(),
                        request.customerId(),
                        request.metric(),
                        request.quantity(),
                        request.eventTime(),
                        receivedAt,
                        request.source(),
                        request.schemaVersion());
        usageEventService.ingest(sanitized);
        log.debug("Accepted usage event {}", request.eventId());
        return ResponseEntity.accepted().build();
    }
}
