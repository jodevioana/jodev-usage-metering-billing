package com.jodev.billing.metering.infrastructure.api;

import com.jodev.billing.metering.model.AggregatedUsage;
import com.jodev.billing.metering.service.AggregationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/aggregates")
public class AggregationController {

    private final AggregationService aggregationService;

    public AggregationController(AggregationService aggregationService) {
        this.aggregationService = aggregationService;
    }

    @GetMapping("/{customerId}")
    @Operation(
            summary = "Get usage aggregates",
            description = "Return aggregated usage for a customer within an optional date range.",
            responses = {
                @ApiResponse(
                        responseCode = "200",
                        description = "Aggregated usage list",
                        content =
                                @Content(
                                        mediaType = "application/json",
                                        array = @ArraySchema(schema = @Schema(implementation = AggregatedUsage.class)))),
                @ApiResponse(
                        responseCode = "401",
                        description = "Unauthorized",
                        content =
                                @Content(
                                        mediaType = "application/json",
                                        schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class))),
                @ApiResponse(
                        responseCode = "500",
                        description = "Unexpected error",
                        content =
                                @Content(
                                        mediaType = "application/json",
                                        schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class)))
            })
    public ResponseEntity<List<AggregatedUsage>> getAggregates(
            @PathVariable String customerId,
            @RequestParam(name = "from", required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate from,
            @RequestParam(name = "to", required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate to) {
        var fromDate = from != null ? from : LocalDate.EPOCH;
        var toDate = to != null ? to : LocalDate.of(3000, 1, 1);
        return ResponseEntity.ok(aggregationService.getAggregates(customerId, fromDate, toDate));
    }
}
