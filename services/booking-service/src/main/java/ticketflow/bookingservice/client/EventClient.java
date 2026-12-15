package ticketflow.bookingservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
import ticketflow.bookingservice.dto.EventResponse;

@FeignClient(name = "event-service", fallbackFactory = EventClientFallbackFactory.class)
public interface EventClient {

    @GetMapping("/api/events/internal/{id}")
    EventResponse getById(@PathVariable("id") Long id);

    @PostMapping("/api/events/internal/{id}/reserve")
    void reserveSeats(@PathVariable("id") Long id, @RequestParam("quantity") int quantity);

    @PostMapping("/api/events/internal/{id}/release")
    void releaseSeats(@PathVariable("id") Long id, @RequestParam("quantity") int quantity);
}
