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
        LocalDateTime issuedAt
) {
    public static TicketResponse from(Ticket t) {
        return new TicketResponse(
                t.getId(), t.getBookingId(), t.getPaymentId(),
                t.getCustomerId(), t.getEventId(),
                t.getTicketCode(), t.getStatus(), t.getIssuedAt()
        );
    }
}
