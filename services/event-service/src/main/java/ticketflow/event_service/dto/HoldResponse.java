package ticketflow.event_service.dto;

import ticketflow.event_service.entity.EventHold;
import ticketflow.event_service.entity.HoldStatus;

import java.time.Instant;
import java.util.UUID;

public record HoldResponse(

        Long id,

        Long eventId,

        UUID reservationId,

        Integer quantity,

        HoldStatus status,

        Instant createdAt,

        Instant expiresAt,

        Instant updatedAt

) {

    public static HoldResponse fromEntity(EventHold hold) {

        return new HoldResponse(
                hold.getId(),
                hold.getEvent().getId(),
                hold.getReservationId(),
                hold.getQuantity(),
                hold.getStatus(),
                hold.getCreatedAt(),
                hold.getExpiresAt(),
                hold.getUpdatedAt()
        );
    }
}