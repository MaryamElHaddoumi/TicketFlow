package ticketflow.event_service.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;

import ticketflow.event_service.dto.EventRequest;
import ticketflow.event_service.dto.EventResponse;
import ticketflow.event_service.entity.Event;
import ticketflow.event_service.entity.EventStatus;
import ticketflow.event_service.repository.EventRepository;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
@Validated
@Transactional(readOnly = true)
public class EventService {

    private final EventRepository repository;
    private final EntityManager entityManager;

    public EventService(EventRepository repository,
                        EntityManager entityManager) {
        this.repository = repository;
        this.entityManager = entityManager;
    }

    // 1. Créer un événement
    @Transactional
    public EventResponse create(
            @NotNull @Valid EventRequest request) {

        Event event = new Event();

        event.setName(request.name().trim());
        event.setDescription(request.description());
        event.setLocation(request.location().trim());
        event.setEventDate(request.eventDate());
        event.setPrice(request.price());
        event.setTotalTickets(request.totalTickets());
        event.setAvailableTickets(request.totalTickets());
        event.setStatus(EventStatus.DRAFT);

        Event savedEvent = repository.save(event);

        return EventResponse.fromEntity(savedEvent);
    }

    // 2. Afficher tous les événements pour l'administration
    public List<EventResponse> getAll() {

        return repository.findAll()
                .stream()
                .map(EventResponse::fromEntity)
                .toList();
    }

    // 3. Consulter un événement public par ID
    public EventResponse get(Long id) {

        Event event = findEvent(id);

        if (!isAvailable(event)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Event not available"
            );
        }

        return EventResponse.fromEntity(event);
    }

    // 4. Consulter un événement pour l'administration
    public EventResponse getForAdmin(Long id) {

        return EventResponse.fromEntity(findEvent(id));
    }

    // 5. Afficher les événements disponibles
    public List<EventResponse> getPublishedEvents() {

        return repository
                .findByStatusAndEventDateAfterAndAvailableTicketsGreaterThan(
                        EventStatus.PUBLISHED,
                        Instant.now(),
                        0
                )
                .stream()
                .map(EventResponse::fromEntity)
                .toList();
    }

    // 6. Modifier un événement
    @Transactional
    public EventResponse update(
            Long id,
            @NotNull @Valid EventRequest request) {

        Event event = findEventForUpdate(id);

        if (event.getStatus() == EventStatus.CLOSED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A closed event cannot be modified"
            );
        }

        int engagedTickets =
                event.getTotalTickets()
                - event.getAvailableTickets();

        if (request.totalTickets() < engagedTickets) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Capacity cannot be lower than engaged tickets"
            );
        }

        if (event.getStatus() == EventStatus.PUBLISHED
                && !request.totalTickets()
                .equals(event.getTotalTickets())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Capacity cannot be changed after publication"
            );
        }

        event.setName(request.name().trim());
        event.setDescription(request.description());
        event.setLocation(request.location().trim());
        event.setEventDate(request.eventDate());
        event.setPrice(request.price());
        event.setTotalTickets(request.totalTickets());

        event.setAvailableTickets(
                request.totalTickets() - engagedTickets
        );

        return EventResponse.fromEntity(
                repository.save(event)
        );
    }

    // 7. Publier un événement
    @Transactional
    public EventResponse publish(Long id) {

        Event event = findEventForUpdate(id);

        if (event.getStatus() != EventStatus.DRAFT) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only draft events can be published"
            );
        }

        if (!event.getEventDate().isAfter(Instant.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Event date must be in the future"
            );
        }

        event.setStatus(EventStatus.PUBLISHED);

        return EventResponse.fromEntity(
                repository.save(event)
        );
    }

    // 8. Clôturer un événement
    @Transactional
    public EventResponse close(Long id) {

        Event event = findEventForUpdate(id);

        if (event.getStatus() != EventStatus.PUBLISHED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only published events can be closed"
            );
        }

        event.setStatus(EventStatus.CLOSED);

        return EventResponse.fromEntity(
                repository.save(event)
        );
    }

    // 9. Rechercher par nom ou lieu
    public List<EventResponse> search(String keyword) {

        String searchText = keyword == null
                ? ""
                : keyword.trim().toLowerCase(Locale.ROOT);

        return getPublishedEvents()
                .stream()
                .filter(event ->
                        event.name()
                                .toLowerCase(Locale.ROOT)
                                .contains(searchText)
                        ||
                        event.location()
                                .toLowerCase(Locale.ROOT)
                                .contains(searchText)
                )
                .toList();
    }

    // 10. Vérifier les places disponibles
    public boolean checkAvailability(Long id, int quantity) {

        if (quantity <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Quantity must be greater than zero"
            );
        }

        Event event = findEvent(id);

        return isAvailable(event)
                && event.getAvailableTickets() >= quantity;
    }

    // Méthode interne de recherche
    private Event findEvent(Long id) {

        return repository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Event not found"
                        )
                );
    }

    // Verrouillage lors des modifications
    private Event findEventForUpdate(Long id) {

        Event event = entityManager.find(
                Event.class,
                id,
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

    // Vérifier si l'événement est ouvert
    private boolean isAvailable(Event event) {

        return event.getStatus() == EventStatus.PUBLISHED
                && event.getEventDate().isAfter(Instant.now())
                && event.getAvailableTickets() > 0;
    }
}