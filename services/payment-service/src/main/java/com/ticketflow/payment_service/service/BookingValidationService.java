package com.ticketflow.payment_service.service;

import com.ticketflow.payment_service.client.BookingClient;
import com.ticketflow.payment_service.dto.BookingResponse;
import com.ticketflow.payment_service.dto.PaymentRequest;
import com.ticketflow.payment_service.exception.InvalidPaymentException;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BookingValidationService {

    private final BookingClient bookingClient;

    @Value("${payment.booking-validation.enabled:false}")
    private boolean validationEnabled;

    public void validateBooking(PaymentRequest request) {

        // Mode simulation : aucune communication externe
        if (!validationEnabled) {
            return;
        }

        BookingResponse booking =
                bookingClient.getBookingById(
                        request.getBookingId());

        if (booking == null) {
            throw new InvalidPaymentException(
                    "Booking not found");
        }

        if (!"PENDING".equalsIgnoreCase(
                booking.getStatus())) {

            throw new InvalidPaymentException(
                    "Booking is not eligible for payment");
        }

        if (booking.getTotalAmount() == null
                || booking.getTotalAmount()
                .compareTo(request.getAmount()) != 0) {

            throw new InvalidPaymentException(
                    "Payment amount does not match booking amount");
        }
    }
}
