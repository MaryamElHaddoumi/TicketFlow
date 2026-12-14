package com.ticketflow.ticketservice.kafka;

import com.ticketflow.ticketservice.service.TicketService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventListener {

    private final TicketService ticketService;

    @KafkaListener(topics = "payment-events", groupId = "ticket-service")
    public void onPaymentEvent(PaymentSucceededEvent event) {
        if (!"PAYMENT_SUCCEEDED".equals(event.getEventType())) {
            return; // On ne traite que les paiements réussis
        }
        log.info("Received PAYMENT_SUCCEEDED for bookingId={} paymentId={}",
                event.getBookingId(), event.getPaymentId());
        try {
            ticketService.issue(
                    event.getBookingId(),
                    event.getPaymentId(),
                    event.getUserId(),
                    null // eventId à compléter lors de l'intégration avec booking-service
            );
        } catch (Exception e) {
            log.error("Failed to issue ticket for paymentId={}: {}", event.getPaymentId(), e.getMessage());
        }
    }
}
