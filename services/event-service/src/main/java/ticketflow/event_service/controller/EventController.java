package ticketflow.event_service.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import ticketflow.event_service.dto.EventResponse;
import ticketflow.event_service.dto.EventRequest;
import ticketflow.event_service.service.EventService;

import java.util.List;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService service;

    public EventController(EventService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    public EventResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @GetMapping
    public List<EventResponse> getAll() {
        return service.getAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EventResponse create(
            @RequestBody EventRequest request) {
        return service.create(request);
    }
}