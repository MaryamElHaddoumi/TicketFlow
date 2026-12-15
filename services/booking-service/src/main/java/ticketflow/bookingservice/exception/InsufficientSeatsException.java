package ticketflow.bookingservice.exception;

public class InsufficientSeatsException extends RuntimeException {

    public InsufficientSeatsException(Long eventId, int requested, int available) {
        super("Places insuffisantes pour l'événement " + eventId
                + " : demandées=" + requested + ", disponibles=" + available);
    }
}
