package com.ticketflow.payment_service.entity;

import com.ticketflow.payment_service.enums.AttemptType;
import com.ticketflow.payment_service.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Audit trail of payment attempts, simulations, webhook callbacks, cancellations, and refunds.
 * Never stores card numbers or sensitive provider secrets.
 */
@Entity
@Table(name = "payment_attempts", indexes = {
        @Index(name = "idx_payment_attempts_payment_id", columnList = "paymentId"),
        @Index(name = "idx_payment_attempts_event_id", columnList = "providerEventId")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long paymentId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AttemptType attemptType;

    @Column(nullable = false, length = 50)
    private String provider;

    @Column(unique = true, length = 255)
    private String providerEventId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentStatus resultingStatus;

    @Column(length = 255)
    private String externalReference;

    @Column(length = 500)
    private String message;

    @Column(length = 100)
    private String actor;

    @Column(length = 100)
    private String correlationId;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
