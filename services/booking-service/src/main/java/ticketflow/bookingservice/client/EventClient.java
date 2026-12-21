package ticketflow.bookingservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
import ticketflow.bookingservice.dto.EventResponse;

@FeignClient(name = "event-service", fallbackFactory = EventClientFallbackFactory.class)
public interface EventClient {

    // Catalogue public — utilisé pour vérifier qu'un événement existe et est disponible
    @GetMapping("/api/events/{id}")
    EventResponse getById(@PathVariable("id") Long id);

    // Vérification de disponibilité
    @GetMapping("/api/events/{id}/availability")
    Boolean checkAvailability(@PathVariable("id") Long id,
                              @RequestParam("quantity") int quantity);
}
