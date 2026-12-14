package ticketflow.bookingservice.dto;

import ticketflow.bookingservice.entity.Booking;
import ticketflow.bookingservice.entity.BookingStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BookingResponse(
        Long id,
        Long customerId,
        Long eventId,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal totalPrice,
        BookingStatus status,
        LocalDateTime expiresAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static BookingResponse from(Booking b) {
        return new BookingResponse(
                b.getId(), b.getCustomerId(), b.getEventId(),
                b.getQuantity(), b.getUnitPrice(), b.getTotalPrice(),
                b.getStatus(), b.getExpiresAt(), b.getCreatedAt(), b.getUpdatedAt()
        );
    }
}
