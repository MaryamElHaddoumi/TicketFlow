package ticketflow.event_service.service;

import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ticketflow.event_service.dto.EventRequest;
import ticketflow.event_service.dto.EventResponse;
import ticketflow.event_service.entity.Event;
import ticketflow.event_service.entity.EventStatus;
import ticketflow.event_service.repository.EventRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@Transactional
public class EventService {

    private final EventRepository repo;

    public EventService(EventRepository repo) {
        this.repo = repo;
    }

    // Catalogue public paginé
    @Transactional(readOnly = true)
    public Page<EventResponse> listPublished(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("eventDate").ascending());
        return repo.findByStatus(EventStatus.PUBLISHED, pageable).map(EventResponse::from);
    }

    // Recherche avancée
    @Transactional(readOnly = true)
    public Page<EventResponse> search(
            String keyword, String category, String location,
            BigDecimal minPrice, BigDecimal maxPrice,
            LocalDateTime from, LocalDateTime to,
            int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("eventDate").ascending());
        return repo.search(keyword, category, location, minPrice, maxPrice, from, to, pageable)
                   .map(EventResponse::from);
    }

    // Fiche événement public (non-brouillon uniquement)
    @Transactional(readOnly = true)
    public EventResponse get(Long id) {
        Event event = findById(id);
        if (event.getStatus() == EventStatus.DRAFT) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found");
        }
        return EventResponse.from(event);
    }

    // Accès interne (pour OpenFeign — retourne aussi les brouillons)
    @Transactional(readOnly = true)
    public EventResponse getInternal(Long id) {
        return EventResponse.from(findById(id));
    }

    // Créer un événement (admin/organisateur)
    public EventResponse create(EventRequest req) {
        Event event = Event.builder()
                .title(req.title())
                .description(req.description())
                .location(req.location())
                .category(req.category())
                .eventDate(req.eventDate())
                .totalCapacity(req.totalCapacity())
                .availableSeats(req.totalCapacity())
                .price(req.price())
                .status(EventStatus.DRAFT)
                .build();
        return EventResponse.from(repo.save(event));
    }

    // Modifier un événement
    public EventResponse update(Long id, EventRequest req) {
        Event event = findById(id);
        event.setTitle(req.title());
        event.setDescription(req.description());
        event.setLocation(req.location());
        event.setCategory(req.category());
        event.setEventDate(req.eventDate());
        event.setTotalCapacity(req.totalCapacity());
        event.setPrice(req.price());
        return EventResponse.from(repo.save(event));
    }

    // Publier un événement
    public EventResponse publish(Long id) {
        Event event = findById(id);
        if (event.getStatus() != EventStatus.DRAFT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only DRAFT events can be published");
        }
        event.setStatus(EventStatus.PUBLISHED);
        return EventResponse.from(repo.save(event));
    }

    // Fermer un événement
    public EventResponse close(Long id) {
        Event event = findById(id);
        if (event.getStatus() != EventStatus.PUBLISHED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only PUBLISHED events can be closed");
        }
        event.setStatus(EventStatus.CLOSED);
        return EventResponse.from(repo.save(event));
    }

    // Réduire les places disponibles (appelé par booking-service)
    public void reserveSeats(Long id, int quantity) {
        Event event = findById(id);
        if (event.getAvailableSeats() < quantity) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Not enough available seats");
        }
        event.setAvailableSeats(event.getAvailableSeats() - quantity);
        repo.saveAndFlush(event);
    }

    // Restituer les places (annulation / expiration)
    public void releaseSeats(Long id, int quantity) {
        Event event = findById(id);
        int restored = Math.min(event.getAvailableSeats() + quantity, event.getTotalCapacity());
        event.setAvailableSeats(restored);
        repo.saveAndFlush(event);
    }

    private Event findById(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Event not found: " + id));
    }
}
