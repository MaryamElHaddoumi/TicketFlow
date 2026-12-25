package com.ticketflow.payment_service.client;

import com.ticketflow.payment_service.dto.BookingResponse;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(
        name = "booking-service",
        fallbackFactory = BookingClientFallbackFactory.class
)
public interface BookingClient {

    @GetMapping("/api/bookings/{id}")
    BookingResponse getBookingById(
            @PathVariable("id") Long id
    );
}
