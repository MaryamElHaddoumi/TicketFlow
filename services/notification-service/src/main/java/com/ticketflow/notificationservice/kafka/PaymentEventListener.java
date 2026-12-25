package com.ticketflow.notificationservice.kafka;

import com.ticketflow.notificationservice.dto.NotificationRequestDto;
import com.ticketflow.notificationservice.enums.NotificationCategory;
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

    @KafkaListener(
            topics = "${notification.topics.payment:payment-events}",
            groupId = "${spring.kafka.consumer.group-id:notification-service}",
            containerFactory = "paymentKafkaListenerContainerFactory")
    public void onPaymentEvent(PaymentEvent event) {
        if (event == null || event.getEventType() == null || event.getEventType().isBlank()) {
            log.warn("Ignoring null/empty payment event payload");
            return;
        }

        log.info("Notification trigger: eventType={} eventId={} bookingId={} correlationId={}",
                event.getEventType(), event.getEventId(), event.getBookingId(), event.getCorrelationId());

        String bookingRef = event.getBookingId() != null ? String.valueOf(event.getBookingId()) : "n/a";
        String amountStr = String.format("%s %s",
                event.getAmount() != null ? event.getAmount() : "?",
                event.getCurrency() != null ? event.getCurrency() : "");
        String txRef = event.getTransactionReference() != null ? event.getTransactionReference() : "n/a";
        String reason = event.getReason() != null && !event.getReason().isBlank() ? event.getReason() : null;

        String subject;
        String body;

        switch (event.getEventType()) {
            case "PAYMENT_SUCCEEDED" -> {
                subject = "Paiement confirmé — Réservation #" + bookingRef;
                body = String.format("Votre paiement de %s a été accepté. Référence : %s.", amountStr.trim(), txRef);
            }
            case "PAYMENT_FAILED" -> {
                subject = "Paiement refusé — Réservation #" + bookingRef;
                body = String.format("Votre paiement de %s a été refusé.%s",
                        amountStr.trim(), reason != null ? " Motif : " + reason : "");
            }
            case "PAYMENT_PENDING" -> {
                subject = "Paiement en attente — Réservation #" + bookingRef;
                body = String.format("Votre paiement de %s est en cours de traitement. Référence : %s.",
                        amountStr.trim(), txRef);
            }
            case "PAYMENT_CANCELLED" -> {
                subject = "Paiement annulé — Réservation #" + bookingRef;
                body = String.format("Votre paiement de %s a été annulé.%s",
                        amountStr.trim(), reason != null ? " Motif : " + reason : "");
            }
            case "PAYMENT_REFUNDED" -> {
                subject = "Remboursement effectué — Réservation #" + bookingRef;
                body = String.format("Un remboursement de %s a été traité. Référence : %s.%s",
                        amountStr.trim(), txRef, reason != null ? " Motif : " + reason : "");
            }
            default -> {
                log.debug("No notification configured for payment eventType={}", event.getEventType());
                return;
            }
        }

        notificationService.dispatch(NotificationRequestDto.builder()
                .eventId(event.getEventId())
                .eventType(event.getEventType())
                .aggregateId(event.getAggregateId() != null ? event.getAggregateId()
                        : (event.getPaymentId() != null ? String.valueOf(event.getPaymentId()) : null))
                .correlationId(event.getCorrelationId())
                .userId(event.getUserId())
                .category(NotificationCategory.TRANSACTIONAL)
                .subject(subject)
                .body(body)
                .build());
    }
}
