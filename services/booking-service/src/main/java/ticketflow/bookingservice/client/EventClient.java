package ticketflow.bookingservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import ticketflow.bookingservice.dto.EventResponse;
import ticketflow.bookingservice.config.FeignRequestInterceptor;

@FeignClient(
    name = "event-service",
    configuration = FeignRequestInterceptor.class
)
public interface EventClient {

    @GetMapping("/api/events/{id}")
    EventResponse getById(@PathVariable("id") Long id);
}