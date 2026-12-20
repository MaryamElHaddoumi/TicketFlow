package com.ticketflow.payment_service.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentProducer {

    private final KafkaTemplate<String, PaymentEvent> kafkaTemplate;

    @Value("${payment.kafka.topic:payment-events}")
    private String topic;

    @Value("${payment.kafka.enabled:false}")
    private boolean kafkaEnabled;

    public void sendPaymentEvent(PaymentEvent event) {
        if (!kafkaEnabled) {
            log.info("Kafka disabled: eventType={} eventId={} paymentId={}",
                    event.getEventType(), event.getEventId(), event.getPaymentId());
            return;
        }

        try {
            kafkaTemplate.send(
                    topic,
                    String.valueOf(event.getBookingId()),
                    event
            ).whenComplete((result, exception) -> {
                if (exception == null) {
                    log.info("Payment event sent: eventType={} eventId={} bookingId={} correlationId={}",
                            event.getEventType(), event.getEventId(),
                            event.getBookingId(), event.getCorrelationId());
                } else {
                    log.error("Failed to send payment event: eventId={} bookingId={} error={}",
                            event.getEventId(), event.getBookingId(), exception.getMessage());
                }
            });
        } catch (Exception exception) {
            log.error("Kafka publication failed: eventId={} error={}",
                    event.getEventId(), exception.getMessage());
        }
    }
}
