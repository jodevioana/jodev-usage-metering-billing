package com.jodev.billing.invoice.infrastructure.api;

import com.jodev.billing.invoice.model.InvoicePreview;
import com.jodev.billing.invoice.service.InvoicePreviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class InvoiceController {

    private final InvoicePreviewService invoicePreviewService;

    public InvoiceController(InvoicePreviewService invoicePreviewService) {
        this.invoicePreviewService = invoicePreviewService;
    }

    @GetMapping("/invoice-preview")
    @Operation(
            summary = "Preview an invoice",
            description = "Calculate an invoice preview for a customer and optional pricing version within a date range.",
            responses = {
                @ApiResponse(
                        responseCode = "200",
                        description = "Invoice preview",
                        content =
                                @Content(
                                        mediaType = "application/json",
                                        schema = @Schema(implementation = InvoicePreview.class))),
                @ApiResponse(
                        responseCode = "400",
                        description = "Bad request",
                        content =
                                @Content(
                                        mediaType = "application/json",
                                        schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class))),
                @ApiResponse(
                        responseCode = "404",
                        description = "No usage found",
                        content =
                                @Content(
                                        mediaType = "application/json",
                                        schema = @Schema(implementation = GlobalExceptionHandler.ApiError.class)))
            })
    public InvoicePreview preview(
            @Parameter(example = "cust-001") @RequestParam String customerId,
            @Parameter(example = "pricing_v1") @RequestParam(required = false) String pricingVersion,
            @Parameter(example = "2026-01-16") @RequestParam(required = false) String startDate,
            @Parameter(example = "2026-01-31") @RequestParam(required = false) String endDate) {
        var from =
                startDate != null ? java.time.LocalDate.parse(startDate) : java.time.LocalDate.EPOCH;
        var to =
                endDate != null
                        ? java.time.LocalDate.parse(endDate)
                        : java.time.LocalDate.of(3000, 1, 1);
        return invoicePreviewService.generatePreview(customerId, pricingVersion, from, to);
    }
}
