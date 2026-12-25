package ticketflow.bookingservice.outbox;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Entité Transactional Outbox.
 *
 * Chaque événement domaine (BookingCreated, BookingCancelled, …) est
 * persisté dans la même transaction que la réservation. Un publisher
 * séparé (OutboxPublisher) lit les événements PENDING et les envoie
 * vers Kafka dès que le service est opérationnel.
 *
 * Ce pattern garantit l'atomicité entre l'état BDD et le message publié,
 * sans XA / two-phase commit.
 */
@Entity
@Table(name = "booking_outbox")
public class OutboxEvent {

    public enum Status { PENDING, SENT, FAILED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "aggregate_id", nullable = false)
    private Long aggregateId;

    @Column(name = "aggregate_type", nullable = false, length = 50)
    private String aggregateType = "Booking";

    @Column(name = "event_type", nullable = false, length = 100)
    private String eventType;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.PENDING;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "sent_at")
    private LocalDateTime sentAt;

    @Column(name = "retry_count", nullable = false)
    private int retryCount = 0;

    @PrePersist
    protected void prePersist() {
        createdAt = LocalDateTime.now();
    }

    // ── Factory methods ──────────────────────────────────────────────────────

    public static OutboxEvent of(Long bookingId, String eventType, String payload) {
        OutboxEvent e = new OutboxEvent();
        e.aggregateId = bookingId;
        e.eventType   = eventType;
        e.payload     = payload;
        return e;
    }

    // ── Getters & Setters ────────────────────────────────────────────────────

    public Long getId() { return id; }

    public Long getAggregateId() { return aggregateId; }
    public void setAggregateId(Long aggregateId) { this.aggregateId = aggregateId; }

    public String getAggregateType() { return aggregateType; }
    public void setAggregateType(String aggregateType) { this.aggregateType = aggregateType; }

    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }

    public String getPayload() { return payload; }
    public void setPayload(String payload) { this.payload = payload; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public LocalDateTime getSentAt() { return sentAt; }
    public void setSentAt(LocalDateTime sentAt) { this.sentAt = sentAt; }

    public int getRetryCount() { return retryCount; }
    public void setRetryCount(int retryCount) { this.retryCount = retryCount; }
}
