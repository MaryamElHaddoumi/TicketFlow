package com.ticketflow.ticketservice.kafka;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Versioned Kafka domain event emitted by ticket-service on ticket-events (§7.3).
 * Consumed by notification-service (TICKET_ISSUED, TICKET_CANCELLED, TICKET_USED).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TicketEvent {
    private String eventId;
    private String eventType;
    @Builder.Default
    private String schemaVersion = "1.0";
    private String aggregateId;
    private String correlationId;
    private Long ticketId;
    private Long bookingId;
    private Long paymentId;
    private Long userId;
    private Long eventRefId;
    private String ticketCode;
    private String status;
    private Instant timestamp;
}
