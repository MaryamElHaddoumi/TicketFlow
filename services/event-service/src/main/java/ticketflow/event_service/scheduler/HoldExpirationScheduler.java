package ticketflow.event_service.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import ticketflow.event_service.entity.EventHold;
import ticketflow.event_service.entity.HoldStatus;
import ticketflow.event_service.repository.EventHoldRepository;
import ticketflow.event_service.service.EventHoldService;

import java.time.Instant;
import java.util.List;

@Component
public class HoldExpirationScheduler {

    private static final Logger logger =
            LoggerFactory.getLogger(HoldExpirationScheduler.class);

    private final EventHoldRepository holdRepository;
    private final EventHoldService holdService;

    public HoldExpirationScheduler(
            EventHoldRepository holdRepository,
            EventHoldService holdService) {

        this.holdRepository = holdRepository;
        this.holdService = holdService;
    }

    @Scheduled(fixedDelayString = "${event.hold.check-interval:30000}")
    public void releaseExpiredHolds() {

        List<EventHold> expiredHolds =
                holdRepository.findExpiredHolds(
                        HoldStatus.HELD,
                        Instant.now()
                );

        for (EventHold hold : expiredHolds) {

            try {

                holdService.expireHold(
                        hold.getEvent().getId(),
                        hold.getReservationId()
                );

            } catch (RuntimeException ex) {

                logger.error(
                        "Erreur pendant le traitement du blocage {}",
                        hold.getId(),
                        ex
                );
            }
        }
    }
}