package com.ticketflow.payment_service.exception;

public class SimulationDisabledException extends RuntimeException {
    public SimulationDisabledException(String message) {
        super(message);
    }
}
