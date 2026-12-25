package com.ticketflow.payment_service.dto;

import com.ticketflow.payment_service.enums.SimulationResult;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SimulatePaymentRequest {

    @NotNull(message = "Simulation result is required")
    private SimulationResult result;

    @Size(max = 500)
    private String reason;
}
