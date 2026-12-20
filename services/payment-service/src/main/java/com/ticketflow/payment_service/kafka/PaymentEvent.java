package com.ticketflow.payment_service.kafka;

import com.ticketflow.payment_service.enums.PaymentStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Versioned Kafka domain event emitted by payment-service (Cahier des charges §7.3).
 * Contains minimized personal data (opaque userId only, no email/card details).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentEvent {

    private String eventId;
    private String eventType;
    @Builder.Default
    private String schemaVersion = "1.0";
    private String aggregateId;
    private String correlationId;
    private Long paymentId;
    private Long bookingId;
    private Long userId;
    private BigDecimal amount;
    private String currency;
    private String provider;
    private String transactionReference;
    private String externalReference;
    private PaymentStatus status;
    private String reason;
    private Instant timestamp;
}
