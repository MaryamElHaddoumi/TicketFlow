package ticketflow.bookingservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventResponse(
        Long id,
        String title,
        String location,
        LocalDateTime eventDate,
        Integer availableSeats,
        BigDecimal price,
        String status
) {}
