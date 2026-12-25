package ticketflow.bookingservice.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import ticketflow.bookingservice.outbox.OutboxEvent;
import ticketflow.bookingservice.outbox.OutboxRepository;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests unitaires de la logique Outbox (persistance uniquement).
 * Vérifie que les événements sont correctement stockés et récupérables.
 */
@DataJpaTest
@ActiveProfiles("test")
class OutboxPublisherTest {

    @Autowired
    OutboxRepository outboxRepository;

    @Test
    @DisplayName("OutboxEvent PENDING est persisté et récupérable")
    void outbox_event_persisted_and_findable() {
        OutboxEvent event = OutboxEvent.of(1L, "BookingCreated",
                "{\"bookingId\":1,\"status\":\"PENDING_PAYMENT\"}");

        outboxRepository.save(event);

        List<OutboxEvent> pending = outboxRepository
                .findByStatusOrderByCreatedAtAsc(OutboxEvent.Status.PENDING);

        assertThat(pending).hasSize(1);
        assertThat(pending.get(0).getEventType()).isEqualTo("BookingCreated");
        assertThat(pending.get(0).getAggregateId()).isEqualTo(1L);
        assertThat(pending.get(0).getStatus()).isEqualTo(OutboxEvent.Status.PENDING);
        assertThat(pending.get(0).getCreatedAt()).isNotNull();
        assertThat(pending.get(0).getRetryCount()).isEqualTo(0);
    }

    @Test
    @DisplayName("OutboxEvent peut être marqué SENT")
    void outbox_event_marked_sent() {
        OutboxEvent event = OutboxEvent.of(2L, "BookingConfirmed", "{\"bookingId\":2}");
        OutboxEvent saved = outboxRepository.save(event);

        saved.setStatus(OutboxEvent.Status.SENT);
        saved.setSentAt(LocalDateTime.now());
        outboxRepository.save(saved);

        var updated = outboxRepository.findById(saved.getId()).orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(OutboxEvent.Status.SENT);
        assertThat(updated.getSentAt()).isNotNull();
    }

    @Test
    @DisplayName("OutboxEvent peut être marqué FAILED après 5 tentatives")
    void outbox_event_marked_failed() {
        OutboxEvent event = OutboxEvent.of(3L, "BookingCancelled", "{\"bookingId\":3}");
        OutboxEvent saved = outboxRepository.save(event);

        saved.setRetryCount(5);
        saved.setStatus(OutboxEvent.Status.FAILED);
        outboxRepository.save(saved);

        var updated = outboxRepository.findById(saved.getId()).orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(OutboxEvent.Status.FAILED);
        assertThat(updated.getRetryCount()).isEqualTo(5);
    }

    @Test
    @DisplayName("findByAggregateIdAndEventType retrouve les événements d'une réservation")
    void find_by_aggregate_and_type() {
        outboxRepository.save(OutboxEvent.of(10L, "BookingCreated", "{}"));
        outboxRepository.save(OutboxEvent.of(10L, "BookingCancelled", "{}"));
        outboxRepository.save(OutboxEvent.of(11L, "BookingCreated", "{}"));

        var results = outboxRepository.findByAggregateIdAndEventType(10L, "BookingCreated");
        assertThat(results).hasSize(1);
        assertThat(results.get(0).getAggregateId()).isEqualTo(10L);
    }

    @Test
    @DisplayName("Les événements SENT ne sont pas retournés par findByStatus(PENDING)")
    void sent_events_not_in_pending_query() {
        OutboxEvent pending = OutboxEvent.of(1L, "BookingCreated", "{}");
        OutboxEvent sent = OutboxEvent.of(2L, "BookingConfirmed", "{}");
        sent.setStatus(OutboxEvent.Status.SENT);

        outboxRepository.saveAll(List.of(pending, sent));

        var pendingList = outboxRepository
                .findByStatusOrderByCreatedAtAsc(OutboxEvent.Status.PENDING);

        assertThat(pendingList).hasSize(1);
        assertThat(pendingList.get(0).getAggregateId()).isEqualTo(1L);
    }
}
