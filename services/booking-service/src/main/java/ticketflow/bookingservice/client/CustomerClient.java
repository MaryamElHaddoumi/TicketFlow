package ticketflow.bookingservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.PathVariable;

import ticketflow.bookingservice.dto.CustomerResponse;

/**
 * Client Feign vers customer-service.
 * API exposée : GET /api/customers/{id}
 */
@FeignClient(name = "customer-service", url = "${booking.customer-url:}")
public interface CustomerClient {

    @GetMapping("/api/customers/{id}")
    CustomerResponse getById(@PathVariable("id") Long id);

    @GetMapping("/api/customers/{id}")
    CustomerResponse getAuthenticated(@PathVariable("id") Long id,
                                      @RequestHeader("Authorization") String authorization);
}
