package ticketflow.event_service.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record EventRequest(
        String title,
        String description,
        String venue,
        Instant startsAt,
        BigDecimal price,
        Integer capacity
) {
}