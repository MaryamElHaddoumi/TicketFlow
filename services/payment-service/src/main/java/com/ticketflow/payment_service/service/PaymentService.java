package com.ticketflow.payment_service.service;

import com.ticketflow.payment_service.audit.AuditLogger;
import com.ticketflow.payment_service.config.CorrelationIdFilter;
import com.ticketflow.payment_service.config.PaymentProperties;
import com.ticketflow.payment_service.dto.*;
import com.ticketflow.payment_service.entity.Payment;
import com.ticketflow.payment_service.entity.PaymentAttempt;
import com.ticketflow.payment_service.enums.AttemptType;
import com.ticketflow.payment_service.enums.PaymentStatus;
import com.ticketflow.payment_service.enums.SimulationResult;
import com.ticketflow.payment_service.exception.*;
import com.ticketflow.payment_service.kafka.PaymentEvent;
import com.ticketflow.payment_service.provider.PaymentProvider;
import com.ticketflow.payment_service.provider.PaymentProviderRegistry;
import com.ticketflow.payment_service.provider.PaymentProviderResult;
import com.ticketflow.payment_service.repository.PaymentAttemptRepository;
import com.ticketflow.payment_service.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class PaymentService {

    private static final String EVENT_SCHEMA_VERSION = "1.0";

    private final PaymentRepository paymentRepository;
    private final PaymentAttemptRepository paymentAttemptRepository;
    private final BookingValidationService bookingValidationService;
    private final PaymentProviderRegistry providerRegistry;
    private final PaymentProperties paymentProperties;
    private final AuditLogger auditLogger;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * Initiate and process a payment with idempotency protection and provider abstraction.
     */
    public PaymentResponse processPayment(PaymentRequest request) {
        return processPayment(request, "system");
    }

    public PaymentResponse processPayment(PaymentRequest request, String actor) {
        if (request.getAmount() == null || request.getAmount().signum() <= 0) {
            throw new InvalidPaymentException("Payment amount must be positive");
        }

        // Idempotency check
        var existingPayment = paymentRepository.findByIdempotencyKey(request.getIdempotencyKey());
        if (existingPayment.isPresent()) {
            Payment existing = existingPayment.get();
            if (!existing.getBookingId().equals(request.getBookingId())
                    || existing.getAmount().compareTo(request.getAmount()) != 0
                    || !existing.getCurrency().equals(request.getCurrency())) {
                throw new DuplicatePaymentException(
                        "Idempotency key already used with different payment details");
            }
            return mapToResponse(existing);
        }

        if (paymentRepository.existsByBookingIdAndStatus(request.getBookingId(), PaymentStatus.SUCCESS)) {
            throw new DuplicatePaymentException("This booking has already been paid");
        }

        if (paymentRepository.existsByBookingIdAndStatus(request.getBookingId(), PaymentStatus.PENDING)) {
            throw new DuplicatePaymentException("A payment is already pending");
        }

        if (request.getSimulationResult() == null) {
            throw new InvalidPaymentException("Simulation result is required");
        }

        String providerName = (request.getProvider() == null || request.getProvider().isBlank())
                ? paymentProperties.getDefaultProvider()
                : request.getProvider().trim().toUpperCase();

        PaymentProvider provider = providerRegistry.getProvider(providerName);
        PaymentProviderResult providerResult = provider.initiatePayment(request);

        BookingResponse booking = bookingValidationService.validateBooking(request);
        Long resolvedUserId = request.getUserId() != null
                ? request.getUserId()
                : (booking != null ? booking.getCustomerId() : null);

        String correlationId = currentCorrelationId();
        String failureReason = (providerResult.getStatus() == PaymentStatus.FAILED
                || providerResult.getStatus() == PaymentStatus.CANCELLED)
                ? providerResult.getMessage()
                : null;

        Payment payment = Payment.builder()
                .bookingId(request.getBookingId())
                .userId(resolvedUserId)
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .idempotencyKey(request.getIdempotencyKey())
                .provider(provider.providerName())
                .paymentMethod(request.getPaymentMethod() != null ? request.getPaymentMethod() : "SIMULATED")
                .externalReference(providerResult.getExternalReference())
                .status(providerResult.getStatus())
                .failureReason(failureReason)
                .correlationId(correlationId)
                .build();

        Payment savedPayment = paymentRepository.saveAndFlush(payment);

        recordAttempt(
                savedPayment,
                AttemptType.INITIATION,
                null,
                providerResult.getExternalReference(),
                providerResult.getMessage(),
                actor,
                correlationId
        );

        auditLogger.log(actor, "PAYMENT_INITIATED", "payment:" + savedPayment.getId(),
                savedPayment.getStatus().name());

        publishPaymentEvent(savedPayment, providerResult.getMessage());

        return mapToResponse(savedPayment);
    }

    /**
     * Simulate an outcome on an existing PENDING payment (FR-009, Cahier §7.2).
     * Strictly disabled when payment.simulation.enabled=false (production).
     */
    public PaymentResponse simulatePayment(Long id, SimulatePaymentRequest request, String actor) {
        if (!paymentProperties.getSimulation().isEnabled()) {
            auditLogger.log(actor, "PAYMENT_SIMULATE_DENIED", "payment:" + id, "DISABLED");
            throw new SimulationDisabledException(
                    "Payment simulation is disabled in this environment");
        }

        Payment payment = findPaymentOrThrow(id);
        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new InvalidPaymentException(
                    "Only pending payments can be simulated (current status: " + payment.getStatus() + ")");
        }

        PaymentProvider provider = providerRegistry.getProvider(payment.getProvider());
        PaymentProviderResult result = provider.simulateOutcome(payment, request.getResult());

        String reason = (request.getReason() != null && !request.getReason().isBlank())
                ? request.getReason()
                : result.getMessage();

        applyStatusTransition(payment, result.getStatus(), result.getExternalReference(), reason);
        Payment updated = paymentRepository.saveAndFlush(payment);

        recordAttempt(
                updated,
                AttemptType.SIMULATION,
                null,
                result.getExternalReference(),
                reason,
                actor,
                currentCorrelationId()
        );

        auditLogger.log(actor, "PAYMENT_SIMULATED", "payment:" + updated.getId(),
                updated.getStatus().name());

        publishPaymentEvent(updated, reason);

        return mapToResponse(updated);
    }

    /**
     * Cancel a PENDING payment.
     */
    public PaymentResponse cancelPayment(Long id, String reason, String actor) {
        Payment payment = findPaymentOrThrow(id);

        if (payment.getStatus() == PaymentStatus.CANCELLED) {
            return mapToResponse(payment);
        }

        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new InvalidPaymentException(
                    "Only pending payments can be cancelled (current status: " + payment.getStatus() + ")");
        }

        String resolvedReason = (reason != null && !reason.isBlank())
                ? reason
                : "Cancelled by requester";

        payment.setStatus(PaymentStatus.CANCELLED);
        payment.setFailureReason(resolvedReason);
        Payment updated = paymentRepository.saveAndFlush(payment);

        recordAttempt(
                updated,
                AttemptType.CANCELLATION,
                null,
                updated.getExternalReference(),
                resolvedReason,
                actor,
                currentCorrelationId()
        );

        auditLogger.log(actor, "PAYMENT_CANCELLED", "payment:" + updated.getId(), "CANCELLED");
        publishPaymentEvent(updated, resolvedReason);

        return mapToResponse(updated);
    }

    /**
     * Process an authenticated provider webhook callback with HMAC verification and idempotency (FR-009).
     */
    public PaymentResponse handleWebhook(
            String providerName,
            String rawPayload,
            String timestampHeader,
            String signatureHeader,
            PaymentWebhookRequest payload) {

        PaymentProvider provider = providerRegistry.getProvider(providerName);
        if (!provider.verifyWebhookSignature(rawPayload, timestampHeader, signatureHeader)) {
            auditLogger.log("webhook:" + provider.providerName(), "WEBHOOK_SIGNATURE_INVALID",
                    "tx:" + (payload != null ? payload.getTransactionReference() : "unknown"), "REJECTED");
            throw new InvalidWebhookSignatureException("Invalid or expired webhook signature");
        }

        // Idempotency by provider eventId
        if (paymentAttemptRepository.existsByProviderEventId(payload.getEventId())) {
            Payment existing = paymentRepository
                    .findByTransactionReference(payload.getTransactionReference())
                    .orElseThrow(() -> new PaymentNotFoundException(
                            "Payment not found for reference: " + payload.getTransactionReference()));
            return mapToResponse(existing);
        }

        Payment payment = paymentRepository
                .findByTransactionReference(payload.getTransactionReference())
                .orElseThrow(() -> new PaymentNotFoundException(
                        "Payment not found for reference: " + payload.getTransactionReference()));

        if (!isValidWebhookTransition(payment.getStatus(), payload.getStatus())) {
            throw new InvalidPaymentException(
                    "Invalid payment status transition: " + payment.getStatus() + " -> " + payload.getStatus());
        }

        boolean statusChanged = payment.getStatus() != payload.getStatus();
        applyStatusTransition(payment, payload.getStatus(), payload.getExternalReference(), payload.getReason());
        Payment updated = paymentRepository.saveAndFlush(payment);

        recordAttempt(
                updated,
                AttemptType.WEBHOOK_CALLBACK,
                payload.getEventId(),
                payload.getExternalReference(),
                payload.getReason() != null ? payload.getReason() : "Webhook processed",
                "webhook:" + provider.providerName(),
                currentCorrelationId()
        );

        auditLogger.log("webhook:" + provider.providerName(), "WEBHOOK_PROCESSED",
                "payment:" + updated.getId(), updated.getStatus().name());

        if (statusChanged) {
            publishPaymentEvent(updated, payload.getReason());
        }

        return mapToResponse(updated);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPaymentById(Long id) {
        return mapToResponse(findPaymentOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getAllPayments() {
        return paymentRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getPaymentsByUserId(Long userId) {
        return paymentRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getPaymentsByBookingId(Long bookingId) {
        return paymentRepository.findByBookingId(bookingId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PaymentAttemptResponse> getPaymentAttempts(Long paymentId) {
        findPaymentOrThrow(paymentId);
        return paymentAttemptRepository.findByPaymentIdOrderByCreatedAtDesc(paymentId)
                .stream()
                .map(this::mapAttemptToResponse)
                .toList();
    }

    public PaymentResponse refundPayment(Long id) {
        return refundPayment(id, null, "admin");
    }

    public PaymentResponse refundPayment(Long id, String reason, String actor) {
        Payment payment = findPaymentOrThrow(id);

        if (payment.getStatus() == PaymentStatus.REFUNDED) {
            return mapToResponse(payment);
        }

        if (payment.getStatus() != PaymentStatus.SUCCESS) {
            throw new InvalidPaymentException("Only successful payments can be refunded");
        }

        PaymentProvider provider = providerRegistry.getProvider(payment.getProvider());
        PaymentProviderResult refundResult = provider.refundPayment(payment, reason);

        payment.setStatus(PaymentStatus.REFUNDED);
        payment.setRefundReason(refundResult.getMessage());
        payment.setRefundReference(refundResult.getExternalReference());
        payment.setRefundedAt(LocalDateTime.now());

        Payment refundedPayment = paymentRepository.saveAndFlush(payment);

        recordAttempt(
                refundedPayment,
                AttemptType.REFUND,
                null,
                refundResult.getExternalReference(),
                refundResult.getMessage(),
                actor,
                currentCorrelationId()
        );

        auditLogger.log(actor, "PAYMENT_REFUNDED", "payment:" + refundedPayment.getId(), "REFUNDED");

        publishPaymentEvent(refundedPayment, refundResult.getMessage());

        return mapToResponse(refundedPayment);
    }

    private Payment findPaymentOrThrow(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new PaymentNotFoundException("Payment not found: " + id));
    }

    private void applyStatusTransition(
            Payment payment,
            PaymentStatus target,
            String externalRef,
            String reason) {
        payment.setStatus(target);
        if (externalRef != null && !externalRef.isBlank()) {
            payment.setExternalReference(externalRef);
        }
        if (target == PaymentStatus.FAILED || target == PaymentStatus.CANCELLED) {
            payment.setFailureReason(reason);
        } else if (target == PaymentStatus.REFUNDED) {
            payment.setRefundReason(reason);
            payment.setRefundedAt(LocalDateTime.now());
        } else if (target == PaymentStatus.SUCCESS) {
            payment.setFailureReason(null);
        }
    }

    private boolean isValidWebhookTransition(PaymentStatus current, PaymentStatus target) {
        if (current == target) {
            return true; // idempotent callback
        }
        return switch (current) {
            case PENDING -> target == PaymentStatus.SUCCESS
                    || target == PaymentStatus.FAILED
                    || target == PaymentStatus.CANCELLED;
            case SUCCESS -> target == PaymentStatus.REFUNDED;
            case FAILED, CANCELLED, REFUNDED -> false;
        };
    }

    private void recordAttempt(
            Payment payment,
            AttemptType type,
            String providerEventId,
            String externalReference,
            String message,
            String actor,
            String correlationId) {

        PaymentAttempt attempt = PaymentAttempt.builder()
                .paymentId(payment.getId())
                .attemptType(type)
                .provider(payment.getProvider() != null ? payment.getProvider() : "SIMULATED")
                .providerEventId(providerEventId)
                .resultingStatus(payment.getStatus())
                .externalReference(externalReference)
                .message(truncate(message, 500))
                .actor(actor)
                .correlationId(correlationId)
                .build();

        paymentAttemptRepository.save(attempt);
    }

    private String currentCorrelationId() {
        String cid = MDC.get(CorrelationIdFilter.MDC_KEY);
        return (cid != null && !cid.isBlank()) ? cid : UUID.randomUUID().toString();
    }

    private String truncate(String value, int max) {
        if (value == null) return null;
        return value.length() > max ? value.substring(0, max) : value;
    }

    private PaymentResponse mapToResponse(Payment payment) {
        return PaymentResponse.builder()
                .id(payment.getId())
                .bookingId(payment.getBookingId())
                .userId(payment.getUserId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .transactionReference(payment.getTransactionReference())
                .externalReference(payment.getExternalReference())
                .provider(payment.getProvider())
                .paymentMethod(payment.getPaymentMethod())
                .status(payment.getStatus())
                .failureReason(payment.getFailureReason())
                .refundReason(payment.getRefundReason())
                .refundReference(payment.getRefundReference())
                .refundedAt(payment.getRefundedAt())
                .correlationId(payment.getCorrelationId())
                .createdAt(payment.getCreatedAt())
                .updatedAt(payment.getUpdatedAt())
                .build();
    }

    private PaymentAttemptResponse mapAttemptToResponse(PaymentAttempt attempt) {
        return PaymentAttemptResponse.builder()
                .id(attempt.getId())
                .paymentId(attempt.getPaymentId())
                .attemptType(attempt.getAttemptType())
                .provider(attempt.getProvider())
                .providerEventId(attempt.getProviderEventId())
                .resultingStatus(attempt.getResultingStatus())
                .externalReference(attempt.getExternalReference())
                .message(attempt.getMessage())
                .actor(attempt.getActor())
                .correlationId(attempt.getCorrelationId())
                .createdAt(attempt.getCreatedAt())
                .build();
    }

    private void publishPaymentEvent(Payment payment, String reason) {
        String eventType = switch (payment.getStatus()) {
            case SUCCESS -> "PAYMENT_SUCCEEDED";
            case FAILED -> "PAYMENT_FAILED";
            case PENDING -> "PAYMENT_PENDING";
            case CANCELLED -> "PAYMENT_CANCELLED";
            case REFUNDED -> "PAYMENT_REFUNDED";
        };

        PaymentEvent event = PaymentEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType(eventType)
                .schemaVersion(EVENT_SCHEMA_VERSION)
                .aggregateId(payment.getId() != null ? String.valueOf(payment.getId()) : null)
                .correlationId(payment.getCorrelationId())
                .paymentId(payment.getId())
                .bookingId(payment.getBookingId())
                .userId(payment.getUserId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .provider(payment.getProvider())
                .transactionReference(payment.getTransactionReference())
                .externalReference(payment.getExternalReference())
                .status(payment.getStatus())
                .reason(reason)
                .timestamp(Instant.now())
                .build();

        eventPublisher.publishEvent(event);
    }
}
