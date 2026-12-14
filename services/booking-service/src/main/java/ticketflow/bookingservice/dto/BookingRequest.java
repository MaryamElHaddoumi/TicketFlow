package ticketflow.bookingservice.dto;

import jakarta.validation.constraints.*;

public record BookingRequest(
        @NotNull @Positive Long customerId,
        @NotNull @Positive Long eventId,
        @NotNull @Min(1) @Max(10) Integer quantity
) {}
