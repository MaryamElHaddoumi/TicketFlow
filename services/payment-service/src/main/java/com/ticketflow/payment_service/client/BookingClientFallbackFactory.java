package com.ticketflow.payment_service.client;

import com.ticketflow.payment_service.exception.InvalidPaymentException;
import com.ticketflow.payment_service.exception.PaymentUnavailableException;

import feign.FeignException;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Component
public class BookingClientFallbackFactory
        implements FallbackFactory<BookingClient> {

    @Override
    public BookingClient create(Throwable cause) {

        return bookingId -> {

            if (cause instanceof FeignException.NotFound) {
                throw new InvalidPaymentException(
                        "Booking not found: " + bookingId);
            }

            throw new PaymentUnavailableException(
                    "Booking Service is temporarily unavailable");
        };
    }
}
