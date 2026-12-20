package com.ticketflow.payment_service.exception;

public class PaymentUnavailableException
        extends RuntimeException {

    public PaymentUnavailableException(String message) {
        super(message);
    }
}