package com.ticketflow.payment_service.dto;

import com.ticketflow.payment_service.enums.AttemptType;
import com.ticketflow.payment_service.enums.PaymentStatus;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentAttemptResponse {

    private Long id;
    private Long paymentId;
    private AttemptType attemptType;
    private String provider;
    private String providerEventId;
    private PaymentStatus resultingStatus;
    private String externalReference;
    private String message;
    private String actor;
    private String correlationId;
    private LocalDateTime createdAt;
}
