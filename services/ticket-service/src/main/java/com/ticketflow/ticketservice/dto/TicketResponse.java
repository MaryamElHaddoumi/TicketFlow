package com.ticketflow.ticketservice.dto;

import com.ticketflow.ticketservice.entity.Ticket;
import com.ticketflow.ticketservice.entity.TicketStatus;

import java.time.LocalDateTime;

public record TicketResponse(
        Long id,
        Long bookingId,
        Long paymentId,
        Long customerId,
        Long eventId,
        String ticketCode,
        TicketStatus status,
        String correlationId,
        LocalDateTime usedAt,
        LocalDateTime cancelledAt,
        LocalDateTime issuedAt,
        LocalDateTime updatedAt
) {
    public static TicketResponse from(Ticket t) {
        return new TicketResponse(
                t.getId(), t.getBookingId(), t.getPaymentId(),
                t.getCustomerId(), t.getEventId(),
                t.getTicketCode(), t.getStatus(),
                t.getCorrelationId(), t.getUsedAt(), t.getCancelledAt(),
                t.getIssuedAt(), t.getUpdatedAt()
        );
    }
}
