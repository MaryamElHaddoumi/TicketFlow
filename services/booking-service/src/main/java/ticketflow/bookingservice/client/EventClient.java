package ticketflow.bookingservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import ticketflow.bookingservice.dto.EventResponse;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import java.time.Instant;

@FeignClient(name = "event-service")
public interface EventClient {

    @GetMapping("/api/events/{id}")
    EventResponse getById(@PathVariable("id") Long id);

    record HoldRequest(String reservationId, int quantity) {}
    record Hold(String reservationId, String status, Instant expiresAt) {}

    @PostMapping("/api/events/{id}/hold")
    Hold hold(@PathVariable("id") Long id, @RequestBody HoldRequest request);

    @PostMapping("/api/events/{id}/confirm")
    Hold confirm(@PathVariable("id") Long id, @RequestParam("reservationId") String reservationId);

    @PostMapping("/api/events/{id}/release")
    Hold release(@PathVariable("id") Long id, @RequestParam("reservationId") String reservationId);
}
