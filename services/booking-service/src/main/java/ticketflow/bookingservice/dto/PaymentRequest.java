package ticketflow.bookingservice.dto;

import java.math.BigDecimal;

public record PaymentRequest(Long bookingId, Long userId, String paymentMethod, BigDecimal amount, String currency,
                             String idempotencyKey, String simulationResult) {}
