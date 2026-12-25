package ticketflow.bookingservice.exception;

import ticketflow.bookingservice.entity.BookingStatus;

public class BookingNotModifiableException extends RuntimeException {

    public BookingNotModifiableException(Long id, BookingStatus currentStatus) {
        super("La réservation " + id + " ne peut pas être modifiée (statut actuel : " + currentStatus + ")");
    }

    public BookingNotModifiableException(String message) {
        super(message);
    }
}
