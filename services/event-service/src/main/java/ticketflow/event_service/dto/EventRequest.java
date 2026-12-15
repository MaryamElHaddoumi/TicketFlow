package ticketflow.event_service.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventRequest(
        @NotBlank String title,
        String description,
        @NotBlank String location,
        @NotBlank String category,
        @NotNull @Future LocalDateTime eventDate,
        @NotNull @Min(1) Integer totalCapacity,
        @NotNull @DecimalMin("0.00") BigDecimal price
) {}
