package com.ticketflow.payment_service.dto;

import com.ticketflow.payment_service.enums.PaymentStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

/**
 * Signed callback payload sent by an external payment provider (or webhook test harness).
 * Never contains card numbers or sensitive customer secrets.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentWebhookRequest {

    @NotBlank(message = "Provider event ID is required")
    @Size(max = 255)
    private String eventId;

    @NotBlank(message = "Transaction reference is required")
    @Size(max = 255)
    private String transactionReference;

    @Size(max = 255)
    private String externalReference;

    @NotNull(message = "Payment status is required")
    private PaymentStatus status;

    @Size(max = 500)
    private String reason;
}
