package ticketflow.bookingservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import ticketflow.bookingservice.dto.EventResponse;

/**
 * Client Feign vers event-service.
 * API exposée : GET /api/events/{id}
 *
 * Note : event-service renvoie actuellement uniquement { "id": Long }.
 * Les champs price / availableTickets sont présents dans le schéma SQL
 * mais pas encore exposés par le service. Voir DÉPENDANCES EXTERNES.
 */
@FeignClient(name = "event-service")
public interface EventClient {

    @GetMapping("/api/events/{id}")
    EventResponse getById(@PathVariable("id") Long id);
}
