package ticketflow.event_service.dto;

import ticketflow.event_service.entity.Event;
import ticketflow.event_service.entity.EventStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventResponse(
        Long id,
        String title,
        String description,
        String location,
        String category,
        LocalDateTime eventDate,
        Integer totalCapacity,
        Integer availableSeats,
        BigDecimal price,
        EventStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static EventResponse from(Event e) {
        return new EventResponse(
                e.getId(), e.getTitle(), e.getDescription(),
                e.getLocation(), e.getCategory(), e.getEventDate(),
                e.getTotalCapacity(), e.getAvailableSeats(), e.getPrice(),
                e.getStatus(), e.getCreatedAt(), e.getUpdatedAt()
        );
    }
}
