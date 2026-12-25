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

    @KafkaListener(
            topics = "${ticket.kafka.payment-topic:payment-events}",
            groupId = "${spring.kafka.consumer.group-id:ticket-service}",
            containerFactory = "paymentKafkaListenerContainerFactory")
    public void onPaymentEvent(PaymentSucceededEvent event) {
        if (event == null || event.getEventType() == null || event.getPaymentId() == null) {
            log.warn("Ignoring null/incomplete payment event payload");
            return;
        }

        switch (event.getEventType()) {
            case "PAYMENT_SUCCEEDED" -> {
                log.info("Issuing ticket for PAYMENT_SUCCEEDED: bookingId={} paymentId={} userId={} correlationId={}",
                        event.getBookingId(), event.getPaymentId(), event.getUserId(), event.getCorrelationId());
                ticketService.issue(
                        event.getBookingId(),
                        event.getPaymentId(),
                        event.getUserId(),
                        event.getEventIdRef(),
                        event.getCorrelationId()
                );
            }
            case "PAYMENT_REFUNDED" -> {
                log.info("Cancelling ticket for PAYMENT_REFUNDED: paymentId={} correlationId={}",
                        event.getPaymentId(), event.getCorrelationId());
                ticketService.cancelByPaymentId(event.getPaymentId());
            }
            default -> log.debug("Ignoring payment eventType={}", event.getEventType());
        }
    }
}
