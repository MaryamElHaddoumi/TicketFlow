package ticketflow.bookingservice.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OutboxRepository extends JpaRepository<OutboxEvent, Long> {

    List<OutboxEvent> findByStatusOrderByCreatedAtAsc(OutboxEvent.Status status);

    List<OutboxEvent> findByAggregateIdAndEventType(Long aggregateId, String eventType);
}
