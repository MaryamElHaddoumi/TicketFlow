package com.ticketflow.payment_service.entity;

import com.ticketflow.payment_service.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "payments", indexes = {
        @Index(name = "idx_payments_booking_id", columnList = "bookingId"),
        @Index(name = "idx_payments_user_id", columnList = "userId"),
        @Index(name = "idx_payments_status", columnList = "status"),
        @Index(name = "idx_payments_external_ref", columnList = "externalReference")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long bookingId;

    private Long userId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false, unique = true)
    private String transactionReference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentStatus status;

    @Column(nullable = false, unique = true)
    private String idempotencyKey;

    @Column(nullable = false, length = 50)
    private String provider;

    @Column(length = 50)
    private String paymentMethod;

    @Column(length = 255)
    private String externalReference;

    @Column(length = 500)
    private String failureReason;

    @Column(length = 500)
    private String refundReason;

    @Column(length = 255)
    private String refundReference;

    private LocalDateTime refundedAt;

    @Column(length = 100)
    private String correlationId;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;

        if (transactionReference == null || transactionReference.isBlank()) {
            transactionReference = UUID.randomUUID().toString();
        }

        if (status == null) {
            status = PaymentStatus.PENDING;
        }

        if (provider == null || provider.isBlank()) {
            provider = "SIMULATED";
        }
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
