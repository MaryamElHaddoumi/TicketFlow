package ticketflow.event_service.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;

import ticketflow.event_service.dto.HoldRequest;
import ticketflow.event_service.dto.HoldResponse;
import ticketflow.event_service.entity.Event;
import ticketflow.event_service.entity.EventHold;
import ticketflow.event_service.entity.EventStatus;
import ticketflow.event_service.entity.HoldStatus;
import ticketflow.event_service.repository.EventHoldRepository;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
@Validated
public class EventHoldService {

    private final EventHoldRepository holdRepository;
    private final EntityManager entityManager;
    private final Duration holdDuration;

    public EventHoldService(
            EventHoldRepository holdRepository,
            EntityManager entityManager,
            @Value("${event.hold.duration:PT15M}")
            Duration holdDuration) {

        if (holdDuration.compareTo(Duration.ofSeconds(1)) < 0) {
            throw new IllegalArgumentException(
                    "Invalid hold duration"
            );
        }

        this.holdRepository = holdRepository;
        this.entityManager = entityManager;
        this.holdDuration = holdDuration;
    }

    // 1. Bloquer temporairement les places
    @Transactional
    public HoldResponse hold(
            Long eventId,
            @NotNull @Valid HoldRequest request) {

        Event event = lockEvent(eventId);

        Optional<EventHold> existing =
                holdRepository.findByReservationIdForUpdate(
                        request.reservationId()
                );

        // Éviter de déduire deux fois les places
        if (existing.isPresent()) {

            EventHold hold = existing.get();

            if (!hold.getEvent().getId().equals(eventId)
                    || !hold.getQuantity().equals(request.quantity())) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Reservation identifier already used"
                );
            }

            expireIfNecessary(event, hold);

            entityManager.flush();

            return HoldResponse.fromEntity(hold);
        }

        Instant now = Instant.now();

        if (event.getStatus() != EventStatus.PUBLISHED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Event is not open for booking"
            );
        }

        if (!event.getEventDate().isAfter(now)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Event date has passed"
            );
        }

        if (event.getAvailableTickets() < request.quantity()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Not enough available tickets"
            );
        }

        event.setAvailableTickets(
                event.getAvailableTickets() - request.quantity()
        );

        Instant expiration = now.plus(holdDuration);

        if (expiration.isAfter(event.getEventDate())) {
            expiration = event.getEventDate();
        }

        EventHold hold = new EventHold(
                event,
                request.reservationId(),
                request.quantity(),
                now,
                expiration
        );

        return HoldResponse.fromEntity(
                holdRepository.saveAndFlush(hold)
        );
    }

    // 2. Confirmer après paiement
    @Transactional
    public HoldResponse confirm(
            Long eventId,
            UUID reservationId) {

        Event event = lockEvent(eventId);

        EventHold hold = lockHold(eventId, reservationId);

        if (hold.getStatus() == HoldStatus.CONFIRMED) {
            return HoldResponse.fromEntity(hold);
        }

        expireIfNecessary(event, hold);

        if (hold.getStatus() == HoldStatus.EXPIRED) {
            entityManager.flush();
            return HoldResponse.fromEntity(hold);
        }

        if (hold.getStatus() != HoldStatus.HELD) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Reservation cannot be confirmed"
            );
        }

        hold.setStatus(HoldStatus.CONFIRMED);

        entityManager.flush();

        return HoldResponse.fromEntity(hold);
    }

    // 3. Libérer les places
    @Transactional
    public HoldResponse release(
            Long eventId,
            UUID reservationId) {

        Event event = lockEvent(eventId);

        EventHold hold = lockHold(eventId, reservationId);

        expireIfNecessary(event, hold);

        if (hold.getStatus() == HoldStatus.RELEASED
                || hold.getStatus() == HoldStatus.EXPIRED) {

            entityManager.flush();

            return HoldResponse.fromEntity(hold);
        }

        if (hold.getStatus() == HoldStatus.CONFIRMED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Confirmed reservation cannot be released"
            );
        }

        event.setAvailableTickets(
                event.getAvailableTickets() + hold.getQuantity()
        );

        hold.setStatus(HoldStatus.RELEASED);

        entityManager.flush();

        return HoldResponse.fromEntity(hold);
    }

    // 4. Traiter une réservation expirée
    @Transactional
    public void expireHold(
            Long eventId,
            UUID reservationId) {

        Event event = lockEvent(eventId);

        EventHold hold = lockHold(eventId, reservationId);

        expireIfNecessary(event, hold);
    }

    // 5. Vérifier la date d'expiration
    private void expireIfNecessary(
            Event event,
            EventHold hold) {

        if (hold.getStatus() == HoldStatus.HELD
                && !hold.getExpiresAt().isAfter(Instant.now())) {

            event.setAvailableTickets(
                    event.getAvailableTickets()
                    + hold.getQuantity()
            );

            hold.setStatus(HoldStatus.EXPIRED);
        }
    }

    // 6. Verrouiller l'événement
    private Event lockEvent(Long eventId) {

        Event event = entityManager.find(
                Event.class,
                eventId,
                LockModeType.PESSIMISTIC_WRITE
        );

        if (event == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Event not found"
            );
        }

        return event;
    }

    // 7. Rechercher et verrouiller le blocage
    private EventHold lockHold(
            Long eventId,
            UUID reservationId) {

        EventHold hold = holdRepository
                .findByReservationIdForUpdate(reservationId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Reservation not found"
                        )
                );

        if (!hold.getEvent().getId().equals(eventId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Reservation does not belong to this event"
            );
        }

        return hold;
    }
}