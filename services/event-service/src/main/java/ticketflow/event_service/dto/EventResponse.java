package ticketflow.event_service.dto;

import ticketflow.event_service.entity.Event;
import ticketflow.event_service.entity.EventStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record EventResponse(

        Long id,
        String name,
        String description,
        String location,
        Instant eventDate,
        BigDecimal price,
        Integer totalTickets,
        Integer availableTickets,
        EventStatus status,
        Instant createdAt

) {

    public static EventResponse fromEntity(Event event) {

        return new EventResponse(
                event.getId(),
                event.getName(),
                event.getDescription(),
                event.getLocation(),
                event.getEventDate(),
                event.getPrice(),
                event.getTotalTickets(),
                event.getAvailableTickets(),
                event.getStatus(),
                event.getCreatedAt()
        );
    }
}