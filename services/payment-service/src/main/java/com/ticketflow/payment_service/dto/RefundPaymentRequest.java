package com.ticketflow.payment_service.dto;

import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RefundPaymentRequest {

    @Size(max = 500)
    private String reason;
}
