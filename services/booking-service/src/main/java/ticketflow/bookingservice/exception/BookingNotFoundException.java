package ticketflow.bookingservice.exception;

public class BookingNotFoundException extends RuntimeException {

    public BookingNotFoundException(Long id) {
        super("Réservation introuvable : id=" + id);
    }
}
