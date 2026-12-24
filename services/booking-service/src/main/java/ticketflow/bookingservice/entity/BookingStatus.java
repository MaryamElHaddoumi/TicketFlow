package ticketflow.bookingservice.entity;

import java.util.EnumSet;
import java.util.Set;

/**
 * Statuts d'une réservation et leur machine à états.
 *
 * <pre>
 * PENDING_PAYMENT ──[pay SUCCESS]──► CONFIRMED
 *      │           ──[pay FAILED]──► PAYMENT_FAILED
 *      │           ──[scheduler]───► EXPIRED
 *      │           ──[cancel]──────► CANCELLED
 *
 * PAYMENT_FAILED  ──[cancel]──────► CANCELLED
 *
 * CONFIRMED/EXPIRED/CANCELLED : terminaux (aucune transition sortante)
 * </pre>
 */
public enum BookingStatus {

    PENDING_PAYMENT,
    CONFIRMED,
    PAYMENT_FAILED,
    EXPIRED,
    CANCELLED;

    // ── Transitions autorisées ────────────────────────────────────────────────

    private static final java.util.Map<BookingStatus, Set<BookingStatus>> ALLOWED =
            new java.util.EnumMap<>(BookingStatus.class);

    static {
        ALLOWED.put(PENDING_PAYMENT,
                EnumSet.of(CONFIRMED, PAYMENT_FAILED, EXPIRED, CANCELLED));
        ALLOWED.put(PAYMENT_FAILED,
                EnumSet.of(CANCELLED));
        ALLOWED.put(CONFIRMED,   EnumSet.noneOf(BookingStatus.class));
        ALLOWED.put(EXPIRED,     EnumSet.noneOf(BookingStatus.class));
        ALLOWED.put(CANCELLED,   EnumSet.noneOf(BookingStatus.class));
    }

    /** Vérifie si la transition vers {@code target} est autorisée. */
    public boolean canTransitionTo(BookingStatus target) {
        return ALLOWED.getOrDefault(this, EnumSet.noneOf(BookingStatus.class))
                      .contains(target);
    }

    /** Retourne true si ce statut est terminal (aucune transition possible). */
    public boolean isTerminal() {
        return ALLOWED.getOrDefault(this, EnumSet.noneOf(BookingStatus.class)).isEmpty();
    }
}
