package com.ticketflow.payment_service.dto;

import com.ticketflow.payment_service.enums.SimulationResult;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentRequest {

    @NotNull(message = "Booking ID is required")
    @Positive(message = "Booking ID must be positive")
    private Long bookingId;

    @Positive(message = "User ID must be positive")
    private Long userId;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
    @Digits(integer = 17, fraction = 2)
    private BigDecimal amount;

    @NotBlank(message = "Currency is required")
    @Pattern(regexp = "[A-Z]{3}", message = "Invalid currency")
    private String currency;

    @NotBlank(message = "Idempotency key is required")
    @Size(max = 255)
    private String idempotencyKey;

    @Size(max = 50)
    private String provider;

    @Size(max = 50)
    private String paymentMethod;

    @NotNull(message = "Simulation result is required")
    private SimulationResult simulationResult;
}
