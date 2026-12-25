package ticketflow.bookingservice.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;


@Component
@ConditionalOnProperty(name = "kafka.enabled", havingValue = "true")
public class OutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

    private final OutboxRepository outboxRepository;

    private final org.springframework.kafka.core.KafkaTemplate<String, String> kafka;

    public OutboxPublisher(OutboxRepository outboxRepository,
                           org.springframework.kafka.core.KafkaTemplate<String, String> kafka) {
        this.kafka = kafka;
        this.outboxRepository = outboxRepository;
    }

    /**
     * Publie les événements PENDING toutes les 5 secondes.
     * En cas d'erreur, incrémente retryCount (max 5 tentatives → FAILED).
     */
    @Scheduled(fixedDelayString = "${outbox.publish-delay:5000}")
    @Transactional
    public void publishPendingEvents() {
        List<OutboxEvent> pending = outboxRepository
                .findByStatusOrderByCreatedAtAsc(OutboxEvent.Status.PENDING);

        for (OutboxEvent event : pending) {
            try {
                publish(event);
                event.setStatus(OutboxEvent.Status.SENT);
                event.setSentAt(LocalDateTime.now());
                log.info("[Outbox] Événement envoyé: type={} bookingId={}",
                        event.getEventType(), event.getAggregateId());
            } catch (Exception ex) {
                int retries = event.getRetryCount() + 1;
                event.setRetryCount(retries);
                if (retries >= 5) {
                    event.setStatus(OutboxEvent.Status.FAILED);
                    log.error("[Outbox] Événement en échec définitif: id={}", event.getId(), ex);
                } else {
                    log.warn("[Outbox] Échec tentative {}/5 pour événement id={}",
                            retries, event.getId(), ex);
                }
            }
            outboxRepository.save(event);
        }
    }

    private void publish(OutboxEvent event) throws Exception {
        kafka.send("booking.events", event.getAggregateId().toString(), event.getPayload())
                .get(15, java.util.concurrent.TimeUnit.SECONDS);
    }
}
