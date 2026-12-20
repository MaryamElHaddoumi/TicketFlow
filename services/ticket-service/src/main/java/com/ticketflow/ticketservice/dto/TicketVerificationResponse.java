package com.ticketflow.ticketservice.dto;

import com.ticketflow.ticketservice.entity.Ticket;
import com.ticketflow.ticketservice.entity.TicketStatus;

import java.time.LocalDateTime;

/**
 * Non-PII ticket verification view returned by code check endpoints (FR-011, §3.5).
 */
public record TicketVerificationResponse(
        String ticketCode,
        TicketStatus status,
        boolean valid,
        Long eventId,
        LocalDateTime issuedAt,
        LocalDateTime usedAt
) {
    public static TicketVerificationResponse from(Ticket t) {
        return new TicketVerificationResponse(
                t.getTicketCode(),
                t.getStatus(),
                t.getStatus() == TicketStatus.VALID,
                t.getEventId(),
                t.getIssuedAt(),
                t.getUsedAt()
        );
    }
}
