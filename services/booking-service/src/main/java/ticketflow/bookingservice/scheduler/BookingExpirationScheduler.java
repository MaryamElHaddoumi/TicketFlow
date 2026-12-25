package ticketflow.bookingservice.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import ticketflow.bookingservice.service.BookingService;

/**
 * Expire automatiquement les réservations PENDING_PAYMENT
 * dont la date d'expiration est dépassée.
 *
 * Fréquence : toutes les 60 secondes (configurable via
 * booking.expiration-cron dans application.yml si nécessaire).
 */
@Component
public class BookingExpirationScheduler {

    private static final Logger log = LoggerFactory.getLogger(BookingExpirationScheduler.class);

    private final BookingService bookingService;

    public BookingExpirationScheduler(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @Scheduled(fixedDelayString = "${booking.expiration-check-delay:60000}")
    public void expireBookings() {
        int count = bookingService.expireBookings();
        if (count > 0) {
            log.info("Scheduler : {} réservation(s) expirée(s)", count);
        }
    }
}
