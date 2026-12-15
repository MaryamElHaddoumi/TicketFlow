package com.ticketflow.ticketservice.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "tickets")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Référence de réservation confirmée */
    @Column(nullable = false)
    private Long bookingId;

    /** ID de paiement ayant déclenché l'émission */
    @Column(nullable = false)
    private Long paymentId;

    @Column(nullable = false)
    private Long customerId;

    @Column(nullable = false)
    private Long eventId;

    /** Code unique non prédictible (UUID) */
    @Column(nullable = false, unique = true)
    private String ticketCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TicketStatus status;

    @Column(nullable = false, updatable = false)
    private LocalDateTime issuedAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void prePersist() {
        issuedAt  = LocalDateTime.now();
        updatedAt = issuedAt;
        if (status == null) status = TicketStatus.VALID;
    }

    @PreUpdate
    void preUpdate() { updatedAt = LocalDateTime.now(); }
}
