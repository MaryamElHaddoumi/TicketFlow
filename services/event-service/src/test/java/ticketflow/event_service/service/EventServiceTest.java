package ticketflow.event_service.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import ticketflow.event_service.dto.EventRequest;
import ticketflow.event_service.dto.EventResponse;
import ticketflow.event_service.entity.Event;
import ticketflow.event_service.entity.EventStatus;
import ticketflow.event_service.repository.EventRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    @Mock
    private EventRepository repository;

    @Mock
    private EntityManager entityManager;

    @InjectMocks
    private EventService service;

    private Event event;
    private EventRequest request;

    @BeforeEach
    void setUp() {

        Instant futureDate = Instant.now()
                .plus(30, ChronoUnit.DAYS);

        event = new Event();

        event.setName("EMSI Tech Conference");
        event.setDescription("Conference informatique");
        event.setLocation("Casablanca");
        event.setEventDate(futureDate);
        event.setPrice(new BigDecimal("150.00"));
        event.setTotalTickets(500);
        event.setAvailableTickets(500);
        event.setStatus(EventStatus.DRAFT);

        request = new EventRequest(
                "EMSI Tech Conference",
                "Conference informatique",
                "Casablanca",
                futureDate,
                new BigDecimal("150.00"),
                500
        );
    }

    private void mockLockedEvent() {

        when(entityManager.find(
                Event.class,
                1L,
                LockModeType.PESSIMISTIC_WRITE
        )).thenReturn(event);
    }

    private void mockSave() {

        when(repository.save(any(Event.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));
    }

    // Test 1 - Creation
    @Test
    void shouldCreateEvent() {

        mockSave();

        EventResponse result = service.create(request);

        assertNotNull(result);
        assertEquals("EMSI Tech Conference", result.name());
        assertEquals("Casablanca", result.location());
        assertEquals(500, result.totalTickets());
        assertEquals(500, result.availableTickets());
        assertEquals(EventStatus.DRAFT, result.status());

        verify(repository).save(any(Event.class));
    }

    // Test 2 - Liste des evenements
    @Test
    void shouldReturnAllEvents() {

        when(repository.findAll())
                .thenReturn(List.of(event));

        List<EventResponse> result = service.getAll();

        assertEquals(1, result.size());
        assertEquals("EMSI Tech Conference",
                result.get(0).name());

        verify(repository).findAll();
    }

    // Test 3 - Consultation
    @Test
    void shouldReturnPublishedEvent() {

        event.setStatus(EventStatus.PUBLISHED);

        when(repository.findById(1L))
                .thenReturn(Optional.of(event));

        EventResponse result = service.get(1L);

        assertNotNull(result);
        assertEquals(EventStatus.PUBLISHED, result.status());
    }

    // Test 4 - Evenement introuvable
    @Test
    void shouldThrowWhenEventNotFound() {

        when(repository.findById(99L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.get(99L)
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );
    }

    // Test 5 - Publication
    @Test
    void shouldPublishEvent() {

        mockLockedEvent();
        mockSave();

        EventResponse result = service.publish(1L);

        assertEquals(EventStatus.PUBLISHED, result.status());

        verify(repository).save(event);
    }

    // Test 6 - Double publication
    @Test
    void shouldRejectAlreadyPublishedEvent() {

        event.setStatus(EventStatus.PUBLISHED);

        mockLockedEvent();

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.publish(1L)
                );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode()
        );

        verify(repository, never()).save(any(Event.class));
    }

    // Test 7 - Cloture
    @Test
    void shouldCloseEvent() {

        event.setStatus(EventStatus.PUBLISHED);

        mockLockedEvent();
        mockSave();

        EventResponse result = service.close(1L);

        assertEquals(EventStatus.CLOSED, result.status());
    }

    // Test 8 - Modification
    @Test
    void shouldUpdateEvent() {

        mockLockedEvent();
        mockSave();

        EventRequest updatedRequest = new EventRequest(
                "Festival Mawazine",
                "Festival musical",
                "Rabat",
                Instant.now().plus(60, ChronoUnit.DAYS),
                new BigDecimal("300.00"),
                800
        );

        EventResponse result =
                service.update(1L, updatedRequest);

        assertEquals("Festival Mawazine", result.name());
        assertEquals("Rabat", result.location());
        assertEquals(800, result.totalTickets());
        assertEquals(800, result.availableTickets());
    }

    // Test 9 - Modification interdite
    @Test
    void shouldRejectClosedEventUpdate() {

        event.setStatus(EventStatus.CLOSED);

        mockLockedEvent();

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.update(1L, request)
                );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode()
        );
    }

    // Test 10 - Disponibilite
    @Test
    void shouldReturnTrueWhenTicketsAvailable() {

        event.setStatus(EventStatus.PUBLISHED);

        when(repository.findById(1L))
                .thenReturn(Optional.of(event));

        assertTrue(service.checkAvailability(1L, 5));
    }

    // Test 11 - Places insuffisantes
    @Test
    void shouldReturnFalseWhenTicketsInsufficient() {

        event.setStatus(EventStatus.PUBLISHED);

        when(repository.findById(1L))
                .thenReturn(Optional.of(event));

        assertFalse(service.checkAvailability(1L, 600));
    }

    // Test 12 - Quantite invalide
    @Test
    void shouldRejectInvalidQuantity() {

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.checkAvailability(1L, 0)
                );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );
    }

    // Test 13 - Masquer les brouillons
    @Test
    void shouldHideDraftEventFromPublic() {

        when(repository.findById(1L))
                .thenReturn(Optional.of(event));

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.get(1L)
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );
    }
}
