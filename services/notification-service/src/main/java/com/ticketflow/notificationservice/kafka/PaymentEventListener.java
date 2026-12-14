package com.ticketflow.notificationservice.kafka;

import com.ticketflow.notificationservice.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventListener {

    private final NotificationService notificationService;

    @KafkaListener(topics = "payment-events", groupId = "notification-service")
    public void onPaymentEvent(PaymentEvent event) {
        log.info("Notification trigger: eventType={} bookingId={}", event.getEventType(), event.getBookingId());

        String recipient = "user-" + event.getUserId() + "@ticketflow.local"; // remplacer par email réel

        switch (event.getEventType()) {
            case "PAYMENT_SUCCEEDED" -> notificationService.send(
                    recipient,
                    "✅ Paiement confirmé — Réservation #" + event.getBookingId(),
                    String.format("Votre paiement de %s %s a été accepté. Référence : %s",
                            event.getAmount(), event.getCurrency(), event.getTransactionReference())
            );
            case "PAYMENT_FAILED" -> notificationService.send(
                    recipient,
                    "❌ Paiement refusé — Réservation #" + event.getBookingId(),
                    String.format("Votre paiement de %s %s a été refusé. Réservation #%s.",
                            event.getAmount(), event.getCurrency(), event.getBookingId())
            );
            case "PAYMENT_REFUNDED" -> notificationService.send(
                    recipient,
                    "↩️ Remboursement effectué — Réservation #" + event.getBookingId(),
                    String.format("Un remboursement de %s %s a été traité. Référence : %s",
                            event.getAmount(), event.getCurrency(), event.getTransactionReference())
            );
            default -> log.debug("No notification configured for eventType={}", event.getEventType());
        }
    }
}
