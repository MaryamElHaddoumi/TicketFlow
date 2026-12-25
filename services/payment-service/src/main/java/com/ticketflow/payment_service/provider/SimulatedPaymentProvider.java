package com.ticketflow.payment_service.provider;

import com.ticketflow.payment_service.dto.PaymentRequest;
import com.ticketflow.payment_service.entity.Payment;
import com.ticketflow.payment_service.enums.PaymentStatus;
import com.ticketflow.payment_service.enums.SimulationResult;
import com.ticketflow.payment_service.exception.InvalidPaymentException;
import com.ticketflow.payment_service.exception.PaymentUnavailableException;
import com.ticketflow.payment_service.security.WebhookSignatureVerifier;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Simulated payment provider for local development, CI, and demo environments.
 * Supports SUCCESS, FAILED, PENDING, CANCELLED, and UNAVAILABLE scenarios without
 * requiring external secrets or processing any real card numbers.
 */
@Component
@RequiredArgsConstructor
public class SimulatedPaymentProvider implements PaymentProvider {

    public static final String PROVIDER_NAME = "SIMULATED";

    private final WebhookSignatureVerifier signatureVerifier;

    @Override
    public String providerName() {
        return PROVIDER_NAME;
    }

    @Override
    public PaymentProviderResult initiatePayment(PaymentRequest request) {
        SimulationResult result = request.getSimulationResult();
        if (result == null) {
            throw new InvalidPaymentException("Simulation result is required");
        }
        return mapOutcome(result, "SIM-");
    }

    @Override
    public PaymentProviderResult simulateOutcome(Payment payment, SimulationResult outcome) {
        if (outcome == null) {
            throw new InvalidPaymentException("Simulation result is required");
        }
        return mapOutcome(outcome, "SIM-");
    }

    @Override
    public PaymentProviderResult refundPayment(Payment payment, String reason) {
        return PaymentProviderResult.builder()
                .status(PaymentStatus.REFUNDED)
                .externalReference("SIM-REF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .message(reason != null && !reason.isBlank() ? reason : "Simulated refund processed")
                .build();
    }

    @Override
    public boolean verifyWebhookSignature(String payload, String timestamp, String signatureHeader) {
        return signatureVerifier.verify(payload, timestamp, signatureHeader);
    }

    private PaymentProviderResult mapOutcome(SimulationResult result, String prefix) {
        PaymentStatus status = switch (result) {
            case SUCCESS -> PaymentStatus.SUCCESS;
            case FAILED -> PaymentStatus.FAILED;
            case PENDING -> PaymentStatus.PENDING;
            case CANCELLED -> PaymentStatus.CANCELLED;
            case UNAVAILABLE -> throw new PaymentUnavailableException(
                    "Payment system is temporarily unavailable");
        };

        String message = switch (status) {
            case SUCCESS -> "Simulated payment approved";
            case FAILED -> "Simulated payment declined";
            case PENDING -> "Simulated payment awaiting confirmation";
            case CANCELLED -> "Simulated payment cancelled";
            default -> "Simulated payment processed";
        };

        return PaymentProviderResult.builder()
                .status(status)
                .externalReference(prefix + UUID.randomUUID().toString().substring(0, 12).toUpperCase())
                .message(message)
                .build();
    }
}
