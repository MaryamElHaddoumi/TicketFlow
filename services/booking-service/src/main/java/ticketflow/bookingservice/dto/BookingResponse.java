package ticketflow.bookingservice.dto;

public record BookingResponse(
        Long id,
        Long eventId,
        String customerId,
        Integer quantity,
        String status
) {
}