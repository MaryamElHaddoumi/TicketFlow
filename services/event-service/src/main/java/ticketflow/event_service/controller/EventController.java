package ticketflow.event_service.controller;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ticketflow.event_service.dto.EventRequest;
import ticketflow.event_service.dto.EventResponse;
import ticketflow.event_service.service.EventService;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService service;

    public EventController(EventService service) {
        this.service = service;
    }

    // ── Catalogue public ────────────────────────────────────────────────────

    @GetMapping
    public Page<EventResponse> list(
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.listPublished(page, size);
    }

    @GetMapping("/search")
    public Page<EventResponse> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) LocalDateTime from,
            @RequestParam(required = false) LocalDateTime to,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.search(keyword, category, location, minPrice, maxPrice, from, to, page, size);
    }

    @GetMapping("/{id}")
    public EventResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    // ── Accès interne (booking-service via OpenFeign) ───────────────────────

    @GetMapping("/internal/{id}")
    public EventResponse getInternal(@PathVariable Long id) {
        return service.getInternal(id);
    }

    @PostMapping("/internal/{id}/reserve")
    public ResponseEntity<Void> reserveSeats(
            @PathVariable Long id,
            @RequestParam int quantity) {
        service.reserveSeats(id, quantity);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/internal/{id}/release")
    public ResponseEntity<Void> releaseSeats(
            @PathVariable Long id,
            @RequestParam int quantity) {
        service.releaseSeats(id, quantity);
        return ResponseEntity.ok().build();
    }

    // ── Administration ──────────────────────────────────────────────────────

    @PostMapping
    public ResponseEntity<EventResponse> create(@Valid @RequestBody EventRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(req));
    }

    @PutMapping("/{id}")
    public EventResponse update(@PathVariable Long id, @Valid @RequestBody EventRequest req) {
        return service.update(id, req);
    }

    @PostMapping("/{id}/publish")
    public EventResponse publish(@PathVariable Long id) {
        return service.publish(id);
    }

    @PostMapping("/{id}/close")
    public EventResponse close(@PathVariable Long id) {
        return service.close(id);
    }
}
