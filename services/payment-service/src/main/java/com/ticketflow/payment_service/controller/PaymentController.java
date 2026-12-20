package com.ticketflow.payment_service.controller;

import com.ticketflow.payment_service.dto.*;
import com.ticketflow.payment_service.exception.InvalidPaymentException;
import com.ticketflow.payment_service.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping({"/api/payments", "/api/v1/payments"})
@RequiredArgsConstructor
@Tag(name = "Payments", description = "Payment, simulation, webhook callback, cancellation, and refund management")
public class PaymentController {

    private final PaymentService paymentService;
    private final JsonMapper jsonMapper;
    private final Validator validator;

    @Operation(
            summary = "Process a payment",
            description = "Initiate a payment with idempotency protection and provider abstraction")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Payment processed"),
            @ApiResponse(responseCode = "400", description = "Invalid payment request"),
            @ApiResponse(responseCode = "409", description = "Duplicate payment"),
            @ApiResponse(responseCode = "503", description = "Payment service unavailable")
    })
    @PostMapping
    public ResponseEntity<PaymentResponse> processPayment(
            @Valid @RequestBody PaymentRequest request,
            Authentication authentication) {

        if (authentication != null && !isAdmin(authentication)) {
            Long tokenUserId = extractUserId(authentication);
            if (tokenUserId != null) {
                request.setUserId(tokenUserId);
            }
        }
        return ResponseEntity.ok(paymentService.processPayment(request, extractActor(authentication)));
    }

    @Operation(
            summary = "Simulate payment outcome",
            description = "Simulates SUCCESS, FAILED, PENDING, CANCELLED, or UNAVAILABLE on a pending payment. Demo/dev profiles only.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Payment simulated"),
            @ApiResponse(responseCode = "400", description = "Invalid simulation request or payment state"),
            @ApiResponse(responseCode = "403", description = "Simulation disabled in this environment"),
            @ApiResponse(responseCode = "404", description = "Payment not found")
    })
    @PostMapping("/{id}/simulate")
    public ResponseEntity<PaymentResponse> simulatePayment(
            @PathVariable Long id,
            @Valid @RequestBody SimulatePaymentRequest request,
            Authentication authentication) {

        assertOwnershipOrAdmin(id, authentication);
        return ResponseEntity.ok(paymentService.simulatePayment(id, request, extractActor(authentication)));
    }

    @Operation(
            summary = "Cancel a pending payment",
            description = "Transitions a PENDING payment to CANCELLED")
    @PostMapping("/{id}/cancel")
    public ResponseEntity<PaymentResponse> cancelPayment(
            @PathVariable Long id,
            @RequestBody(required = false) RefundPaymentRequest request,
            Authentication authentication) {

        assertOwnershipOrAdmin(id, authentication);
        String reason = request != null ? request.getReason() : null;
        return ResponseEntity.ok(paymentService.cancelPayment(id, reason, extractActor(authentication)));
    }

    @Operation(
            summary = "Receive provider webhook callback",
            description = "Authenticated via HMAC-SHA256 signature (X-Webhook-Signature & X-Webhook-Timestamp), anti-replay checked, and idempotent.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Webhook processed"),
            @ApiResponse(responseCode = "400", description = "Invalid webhook payload or transition"),
            @ApiResponse(responseCode = "401", description = "Invalid or expired webhook signature"),
            @ApiResponse(responseCode = "404", description = "Payment not found")
    })
    @PostMapping("/webhooks/{provider}")
    public ResponseEntity<PaymentResponse> handleWebhook(
            @PathVariable String provider,
            @RequestHeader(value = "X-Webhook-Timestamp", required = false) String timestampHeader,
            @RequestHeader(value = "X-Webhook-Signature", required = false) String signatureHeader,
            @RequestBody String rawPayload) {

        PaymentWebhookRequest payload;
        try {
            payload = jsonMapper.readValue(rawPayload, PaymentWebhookRequest.class);
        } catch (Exception e) {
            throw new InvalidPaymentException("Invalid webhook JSON payload");
        }

        Set<ConstraintViolation<PaymentWebhookRequest>> violations = validator.validate(payload);
        if (!violations.isEmpty()) {
            String message = violations.stream()
                    .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                    .collect(Collectors.joining(", "));
            throw new InvalidPaymentException("Invalid webhook payload: " + message);
        }

        return ResponseEntity.ok(paymentService.handleWebhook(
                provider, rawPayload, timestampHeader, signatureHeader, payload));
    }

    @Operation(summary = "Get current authenticated user's payments")
    @GetMapping("/me")
    public ResponseEntity<List<PaymentResponse>> getMyPayments(Authentication authentication) {
        Long userId = extractUserId(authentication);
        if (userId == null) {
            throw new AccessDeniedException("User identifier not present in token");
        }
        return ResponseEntity.ok(paymentService.getPaymentsByUserId(userId));
    }

    @Operation(summary = "Get payment by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Payment found"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "404", description = "Payment not found")
    })
    @GetMapping("/{id}")
    public ResponseEntity<PaymentResponse> getPaymentById(
            @PathVariable Long id,
            Authentication authentication) {

        PaymentResponse payment = paymentService.getPaymentById(id);
        if (authentication != null && !isAdmin(authentication)) {
            Long tokenUserId = extractUserId(authentication);
            if (payment.getUserId() != null && (tokenUserId == null || !payment.getUserId().equals(tokenUserId))) {
                throw new AccessDeniedException("You cannot access another user's payment");
            }
        }
        return ResponseEntity.ok(payment);
    }

    @Operation(summary = "Get all payments (ADMIN)")
    @GetMapping
    public ResponseEntity<List<PaymentResponse>> getAllPayments() {
        return ResponseEntity.ok(paymentService.getAllPayments());
    }

    @Operation(summary = "Get payments by booking ID")
    @GetMapping("/booking/{bookingId}")
    public ResponseEntity<List<PaymentResponse>> getPaymentsByBookingId(
            @PathVariable Long bookingId,
            Authentication authentication) {

        List<PaymentResponse> payments = paymentService.getPaymentsByBookingId(bookingId);
        if (authentication != null && !isAdmin(authentication)) {
            Long tokenUserId = extractUserId(authentication);
            payments = payments.stream()
                    .filter(p -> p.getUserId() == null || (tokenUserId != null && p.getUserId().equals(tokenUserId)))
                    .toList();
        }
        return ResponseEntity.ok(payments);
    }

    @Operation(summary = "Get audit attempts for a payment (ADMIN)")
    @GetMapping("/{id}/attempts")
    public ResponseEntity<List<PaymentAttemptResponse>> getPaymentAttempts(@PathVariable Long id) {
        return ResponseEntity.ok(paymentService.getPaymentAttempts(id));
    }

    @Operation(
            summary = "Refund a payment (ADMIN)",
            description = "Refund a successful payment idempotently")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Payment refunded"),
            @ApiResponse(responseCode = "400", description = "Refund not allowed"),
            @ApiResponse(responseCode = "404", description = "Payment not found")
    })
    @PostMapping("/{id}/refund")
    public ResponseEntity<PaymentResponse> refundPayment(
            @PathVariable Long id,
            @RequestBody(required = false) RefundPaymentRequest request,
            Authentication authentication) {

        String reason = request != null ? request.getReason() : null;
        return ResponseEntity.ok(paymentService.refundPayment(id, reason, extractActor(authentication)));
    }

    private void assertOwnershipOrAdmin(Long paymentId, Authentication authentication) {
        if (authentication == null || isAdmin(authentication)) {
            return;
        }
        PaymentResponse payment = paymentService.getPaymentById(paymentId);
        Long tokenUserId = extractUserId(authentication);
        if (payment.getUserId() != null && (tokenUserId == null || !payment.getUserId().equals(tokenUserId))) {
            throw new AccessDeniedException("You cannot modify another user's payment");
        }
    }

    private boolean isAdmin(Authentication authentication) {
        if (authentication == null) return false;
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(a -> "ROLE_ADMIN".equals(a));
    }

    private String extractActor(Authentication authentication) {
        if (authentication == null) return "anonymous";
        if (authentication.getPrincipal() instanceof Jwt jwt) {
            String preferred = jwt.getClaimAsString("preferred_username");
            if (preferred != null && !preferred.isBlank()) {
                return preferred;
            }
            if (jwt.getSubject() != null) {
                return jwt.getSubject();
            }
        }
        return authentication.getName();
    }

    private Long extractUserId(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            return null;
        }
        Object claim = jwt.getClaim("customerId");
        if (claim == null) {
            claim = jwt.getClaim("userId");
        }
        if (claim instanceof Number n) {
            return n.longValue();
        }
        if (claim instanceof String s && !s.isBlank()) {
            try {
                return Long.parseLong(s.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}
