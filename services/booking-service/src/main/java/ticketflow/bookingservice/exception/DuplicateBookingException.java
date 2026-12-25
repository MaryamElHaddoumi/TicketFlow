package ticketflow.bookingservice.exception;

public class DuplicateBookingException extends RuntimeException {

    public DuplicateBookingException(String idempotencyKey) {
        super("Réservation déjà existante pour la clé d'idempotence : " + idempotencyKey);
    }
}
