package com.ticketflow.payment_service.provider;

import com.ticketflow.payment_service.dto.PaymentRequest;
import com.ticketflow.payment_service.entity.Payment;
import com.ticketflow.payment_service.enums.SimulationResult;

/**
 * Port / adapter contract separating TicketFlow payment orchestration from
 * concrete payment providers (simulated mode, Stripe, CMI, etc.).
 */
public interface PaymentProvider {

    String providerName();

    PaymentProviderResult initiatePayment(PaymentRequest request);

    PaymentProviderResult simulateOutcome(Payment payment, SimulationResult outcome);

    PaymentProviderResult refundPayment(Payment payment, String reason);

    boolean verifyWebhookSignature(String payload, String timestamp, String signatureHeader);
}
