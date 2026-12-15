package com.ticketflow.notificationservice.kafka;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@NoArgsConstructor
public class PaymentEvent {
    private String     eventId;
    private String     eventType;
    private Long       paymentId;
    private Long       bookingId;
    private Long       userId;
    private BigDecimal amount;
    private String     currency;
    private String     transactionReference;
    private String     status;
    private Instant    timestamp;
}
