package com.ticketflow.ticketservice.kafka;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

/** Événement Kafka émis par payment-service après un paiement réussi. */
@Data
@NoArgsConstructor
public class PaymentSucceededEvent {
    private String     eventId;
    private String     eventType;      // PAYMENT_SUCCEEDED
    private Long       paymentId;
    private Long       bookingId;
    private Long       userId;
    private BigDecimal amount;
    private String     currency;
    private String     transactionReference;
    private String     status;
    private Instant    timestamp;
}
