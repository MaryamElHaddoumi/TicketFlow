package com.ticketflow.payment_service.dto;

import com.ticketflow.payment_service.enums.PaymentStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentResponse {

    private Long id;
    private Long bookingId;
    private Long userId;
    private BigDecimal amount;
    private String currency;
    private String transactionReference;
    private String externalReference;
    private String provider;
    private String paymentMethod;
    private PaymentStatus status;
    private String failureReason;
    private String refundReason;
    private String refundReference;
    private LocalDateTime refundedAt;
    private String correlationId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
