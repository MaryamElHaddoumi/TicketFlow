package com.ticketflow.ticketservice.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class TicketEventProducer {

    private final KafkaTemplate<String, TicketEvent> kafkaTemplate;

    @Value("${ticket.kafka.topic:ticket-events}")
    private String topic;

    @Value("${ticket.kafka.enabled:true}")
    private boolean kafkaEnabled;

    public void sendTicketEvent(TicketEvent event) {
        if (!kafkaEnabled) {
            log.info("Ticket Kafka disabled: eventType={} ticketCode={}",
                    event.getEventType(), event.getTicketCode());
            return;
        }

        try {
            kafkaTemplate.send(topic, String.valueOf(event.getBookingId()), event)
                    .whenComplete((res, ex) -> {
                        if (ex == null) {
                            log.info("Ticket event sent: eventType={} ticketId={} bookingId={} correlationId={}",
                                    event.getEventType(), event.getTicketId(),
                                    event.getBookingId(), event.getCorrelationId());
                        } else {
                            log.error("Failed to send ticket event: eventId={} error={}",
                                    event.getEventId(), ex.getMessage());
                        }
                    });
        } catch (Exception e) {
            log.error("Ticket Kafka publication failed: eventId={} error={}",
                    event.getEventId(), e.getMessage());
        }
    }
}
