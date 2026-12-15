package com.ticketflow.payment_service.kafka;

import com.ticketflow.payment_service.enums.PaymentStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentEvent {

    private String eventId;
    private String eventType;
    private Long paymentId;
    private Long bookingId;
    private BigDecimal amount;
    private String currency;
    private String transactionReference;
    private PaymentStatus status;
    private Instant timestamp;
}
