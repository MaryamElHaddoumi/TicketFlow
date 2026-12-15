package ticketflow.event_service.service;

import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import ticketflow.event_service.dto.EventResponse;
import ticketflow.event_service.dto.EventRequest;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class EventService {

    private final Map<Long, EventResponse> events =
            new ConcurrentHashMap<>(Map.of(
                1L, new EventResponse(1L),
                2L, new EventResponse(2L)
            ));

    private final AtomicLong counter = new AtomicLong(2);

    public EventResponse get(Long id) {

        EventResponse event = events.get(id);

        if (event == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Event not found"
            );
        }

        return event;
    }

    public List<EventResponse> getAll() {
        return List.copyOf(events.values());
    }

    public EventResponse create(EventRequest request) {

        Long id = counter.incrementAndGet();

        EventResponse event = new EventResponse(
                id,
                request.title(),
                request.description(),
                request.venue(),
                request.startsAt(),
                request.price(),
                request.capacity()
        );

        events.put(id, event);

        return event;
    }
}