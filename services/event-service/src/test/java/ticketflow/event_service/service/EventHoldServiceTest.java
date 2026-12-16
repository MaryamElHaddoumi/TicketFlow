package ticketflow.event_service.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventHoldServiceTest {

    @Mock
    private EventHoldRepository repository;

    @Mock
    private EntityManager entityManager;

    private EventHoldService service;
    private Event event;
    private UUID reservationId;

    @BeforeEach
    void setUp() {

        service = new EventHoldService(
                repository,
                entityManager,
                Duration.ofMinutes(15)
        );

        event = new Event();

        ReflectionTestUtils.setField(event, "id", 1L);

        event.setName("EMSI Conference");
        event.setLocation("Casablanca");
        event.setTotalTickets(500);
        event.setAvailableTickets(500);
        event.setStatus(EventStatus.PUBLISHED);
        event.setEventDate(
                Instant.now().plus(Duration.ofDays(30))
        );

        reservationId = UUID.randomUUID();

        when(entityManager.find(
                Event.class,
                1L,
                LockModeType.PESSIMISTIC_WRITE
        )).thenReturn(event);
    }

    private EventHold createHold() {

        return new EventHold(
                event,
                reservationId,
                5,
                Instant.now(),
                Instant.now().plusSeconds(900)
        );
    }

    // Test 1 - Blocage
    @Test
    void shouldHoldTickets() {

        HoldRequest request =
                new HoldRequest(reservationId, 5);

        when(repository.findByReservationIdForUpdate(reservationId))
                .thenReturn(Optional.empty());

        when(repository.saveAndFlush(any(EventHold.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        HoldResponse result = service.hold(1L, request);

        assertEquals(HoldStatus.HELD, result.status());
        assertEquals(5, result.quantity());
        assertEquals(495, event.getAvailableTickets());

        verify(repository).saveAndFlush(any(EventHold.class));
    }

    // Test 2 - Confirmation
    @Test
    void shouldConfirmTickets() {

        EventHold hold = createHold();

        event.setAvailableTickets(495);

        when(repository.findByReservationIdForUpdate(reservationId))
                .thenReturn(Optional.of(hold));

        HoldResponse result =
                service.confirm(1L, reservationId);

        assertEquals(HoldStatus.CONFIRMED, result.status());
        assertEquals(495, event.getAvailableTickets());
    }

    // Test 3 - Liberation
    @Test
    void shouldReleaseTickets() {

        EventHold hold = createHold();

        event.setAvailableTickets(495);

        when(repository.findByReservationIdForUpdate(reservationId))
                .thenReturn(Optional.of(hold));

        HoldResponse result =
                service.release(1L, reservationId);

        assertEquals(HoldStatus.RELEASED, result.status());
        assertEquals(500, event.getAvailableTickets());
    }

    // Test 4 - Expiration
    @Test
    void shouldExpireHold() {

        event.setAvailableTickets(495);

        EventHold hold = new EventHold(
                event,
                reservationId,
                5,
                Instant.now().minusSeconds(1000),
                Instant.now().minusSeconds(100)
        );

        when(repository.findByReservationIdForUpdate(reservationId))
                .thenReturn(Optional.of(hold));

        service.expireHold(1L, reservationId);

        assertEquals(HoldStatus.EXPIRED, hold.getStatus());
        assertEquals(500, event.getAvailableTickets());
    }

    // Test 5 - Idempotence
    @Test
    void shouldNotDeductTicketsTwice() {

        EventHold hold = createHold();

        event.setAvailableTickets(495);

        when(repository.findByReservationIdForUpdate(reservationId))
                .thenReturn(Optional.of(hold));

        HoldRequest request =
                new HoldRequest(reservationId, 5);

        HoldResponse result = service.hold(1L, request);

        assertEquals(HoldStatus.HELD, result.status());
        assertEquals(495, event.getAvailableTickets());

        verify(repository, never())
                .saveAndFlush(any(EventHold.class));
    }

    // Test 6 - Places insuffisantes
    @Test
    void shouldRejectInsufficientTickets() {

        HoldRequest request =
                new HoldRequest(reservationId, 600);

        when(repository.findByReservationIdForUpdate(reservationId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.hold(1L, request)
                );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode()
        );

        assertEquals(500, event.getAvailableTickets());
    }

    // Test 7 - Evenement ferme
    @Test
    void shouldRejectClosedEvent() {

        event.setStatus(EventStatus.CLOSED);

        HoldRequest request =
                new HoldRequest(reservationId, 5);

        when(repository.findByReservationIdForUpdate(reservationId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.hold(1L, request)
                );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode()
        );

        assertEquals(500, event.getAvailableTickets());
    }

    // Test 8 - Double liberation
    @Test
    void shouldNotReleaseTwice() {

        EventHold hold = createHold();

        hold.setStatus(HoldStatus.RELEASED);

        when(repository.findByReservationIdForUpdate(reservationId))
                .thenReturn(Optional.of(hold));

        HoldResponse result =
                service.release(1L, reservationId);

        assertEquals(HoldStatus.RELEASED, result.status());
        assertEquals(500, event.getAvailableTickets());
    }

    // Test 9 - Double confirmation
    @Test
    void shouldNotConfirmTwice() {

        EventHold hold = createHold();

        hold.setStatus(HoldStatus.CONFIRMED);

        event.setAvailableTickets(495);

        when(repository.findByReservationIdForUpdate(reservationId))
                .thenReturn(Optional.of(hold));

        HoldResponse result =
                service.confirm(1L, reservationId);

        assertEquals(HoldStatus.CONFIRMED, result.status());
        assertEquals(495, event.getAvailableTickets());
    }

    // Test 10 - Reservation inexistante
    @Test
    void shouldRejectUnknownReservation() {

        when(repository.findByReservationIdForUpdate(reservationId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.confirm(1L, reservationId)
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );
    }
}
