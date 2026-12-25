package com.ticketflow.ticketservice.kafka;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Mirrors payment-service's versioned PaymentEvent schema (Cahier §7.3).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentSucceededEvent {
    private String eventId;
    private String eventType; // PAYMENT_SUCCEEDED, PAYMENT_REFUNDED, ...
    private String schemaVersion;
    private String aggregateId;
    private String correlationId;
    private Long paymentId;
    private Long bookingId;
    private Long userId;
    private Long eventIdRef;
    private BigDecimal amount;
    private String currency;
    private String provider;
    private String transactionReference;
    private String externalReference;
    private String status;
    private String reason;
    private Instant timestamp;
}
