package com.ticketflow.ticketservice.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "tickets", indexes = {
        @Index(name = "idx_tickets_booking_id", columnList = "bookingId"),
        @Index(name = "idx_tickets_customer_id", columnList = "customerId"),
        @Index(name = "idx_tickets_event_id", columnList = "eventId"),
        @Index(name = "idx_tickets_status", columnList = "status")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Référence de réservation confirmée */
    @Column(nullable = false)
    private Long bookingId;

    /** ID de paiement ayant déclenché l'émission (unicité pour idempotence) */
    @Column(nullable = false, unique = true)
    private Long paymentId;

    private Long customerId;

    private Long eventId;

    /** Code unique non prédictible (UUID) — ne contient aucune donnée personnelle (FR-011) */
    @Column(nullable = false, unique = true, length = 100)
    private String ticketCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TicketStatus status;

    @Column(length = 100)
    private String correlationId;

    private LocalDateTime usedAt;

    private LocalDateTime cancelledAt;

    @Column(nullable = false, updatable = false)
    private LocalDateTime issuedAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void prePersist() {
        issuedAt = LocalDateTime.now();
        updatedAt = issuedAt;
        if (status == null) status = TicketStatus.VALID;
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
