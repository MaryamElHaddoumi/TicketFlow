package ticketflow.bookingservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import ticketflow.bookingservice.dto.CustomerResponse;

/**
 * Client Feign vers customer-service.
 * API exposée : GET /api/customers/{id}
 */
@FeignClient(name = "customer-service")
public interface CustomerClient {

    @GetMapping("/api/customers/{id}")
    CustomerResponse getById(@PathVariable("id") Long id);
}
