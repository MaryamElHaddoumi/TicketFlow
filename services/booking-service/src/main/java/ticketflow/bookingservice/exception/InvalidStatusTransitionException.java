package ticketflow.bookingservice.exception;

import ticketflow.bookingservice.entity.BookingStatus;

/**
 * Levée lors d'une transition de statut interdite.
 */
public class InvalidStatusTransitionException extends RuntimeException {

    public InvalidStatusTransitionException(Long bookingId,
                                            BookingStatus from,
                                            BookingStatus to) {
        super("Transition interdite pour la réservation " + bookingId
                + " : " + from + " → " + to);
    }

    public InvalidStatusTransitionException(String message) {
        super(message);
    }
}
