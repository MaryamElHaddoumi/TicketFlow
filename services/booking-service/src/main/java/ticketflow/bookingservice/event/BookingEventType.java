package ticketflow.bookingservice.event;

/**
 * Types d'événements publiés dans l'Outbox / Kafka.
 * Noms utilisés comme topics et discriminants dans le payload.
 */
public final class BookingEventType {

    private BookingEventType() {}

    public static final String BOOKING_CREATED        = "BookingCreated";
    public static final String BOOKING_CONFIRMED      = "BookingConfirmed";
    public static final String BOOKING_CANCELLED      = "BookingCancelled";
    public static final String BOOKING_EXPIRED        = "BookingExpired";
    public static final String PAYMENT_FAILED         = "PaymentFailed";
    public static final String SEATS_RELEASE_REQUESTED = "SeatsReleaseRequested";
}
