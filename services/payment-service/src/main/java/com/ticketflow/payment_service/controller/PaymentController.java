package com.ticketflow.payment_service.controller;

import com.ticketflow.payment_service.dto.PaymentRequest;
import com.ticketflow.payment_service.dto.PaymentResponse;
import com.ticketflow.payment_service.service.PaymentService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Tag(
        name = "Payments",
        description = "Payment and refund management"
)
public class PaymentController {

    private final PaymentService paymentService;

    @Operation(
            summary = "Process a payment",
            description = "Simulate a payment with idempotency protection"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "Payment processed"),
            @ApiResponse(responseCode = "400",
                    description = "Invalid payment request"),
            @ApiResponse(responseCode = "409",
                    description = "Duplicate payment"),
            @ApiResponse(responseCode = "503",
                    description = "Payment service unavailable")
    })
    @PostMapping
    public ResponseEntity<PaymentResponse> processPayment(
            @Valid @RequestBody PaymentRequest request) {

        return ResponseEntity.ok(
                paymentService.processPayment(request));
    }

    @Operation(summary = "Get payment by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "Payment found"),
            @ApiResponse(responseCode = "404",
                    description = "Payment not found")
    })
    @GetMapping("/{id}")
    public ResponseEntity<PaymentResponse> getPaymentById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                paymentService.getPaymentById(id));
    }

    @Operation(summary = "Get all payments")
    @GetMapping
    public ResponseEntity<List<PaymentResponse>> getAllPayments() {

        return ResponseEntity.ok(
                paymentService.getAllPayments());
    }

    @Operation(summary = "Get payments by booking ID")
    @GetMapping("/booking/{bookingId}")
    public ResponseEntity<List<PaymentResponse>> getPaymentsByBookingId(
            @PathVariable Long bookingId) {

        return ResponseEntity.ok(
                paymentService.getPaymentsByBookingId(bookingId));
    }

    @Operation(
            summary = "Refund a payment",
            description = "Refund a successful payment"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "Payment refunded"),
            @ApiResponse(responseCode = "400",
                    description = "Refund not allowed"),
            @ApiResponse(responseCode = "404",
                    description = "Payment not found")
    })
    @PostMapping("/{id}/refund")
    public ResponseEntity<PaymentResponse> refundPayment(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                paymentService.refundPayment(id));
    }
}
