package ticketflow.bookingservice.exception;

/**
 * Levée quand event-service ne retourne pas les données nécessaires
 * (prix ou disponibilité) et que booking.require-event-data=true.
 */
public class EventDataUnavailableException extends RuntimeException {

    public EventDataUnavailableException(Long eventId, String missingField) {
        super("event-service ne fournit pas '" + missingField
                + "' pour l'événement id=" + eventId
                + ". Réservation impossible tant que le contrat event-service n'est pas complet.");
    }
}
