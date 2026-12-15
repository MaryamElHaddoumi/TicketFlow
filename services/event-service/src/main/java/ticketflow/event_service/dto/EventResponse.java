package ticketflow.event_service.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record EventResponse(
        Long id,
        String title,
        String description,
        String venue,
        Instant startsAt,
        BigDecimal price,
        Integer capacity
) {
    public EventResponse(Long id) {
        this(id, null, null, null, null, null, null);
    }
}