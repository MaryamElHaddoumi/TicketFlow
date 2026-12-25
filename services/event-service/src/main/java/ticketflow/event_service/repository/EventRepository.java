package ticketflow.event_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import ticketflow.event_service.entity.Event;
import ticketflow.event_service.entity.EventStatus;

import java.time.Instant;
import java.util.List;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {

    List<Event> findByStatus(EventStatus status);

    List<Event> findByNameContainingIgnoreCase(String name);

    List<Event> findByLocationContainingIgnoreCase(String location);

    List<Event> findByStatusAndEventDateAfter(
            EventStatus status,
            Instant date
    );

    List<Event> findByStatusAndEventDateAfterAndAvailableTicketsGreaterThan(
            EventStatus status,
            Instant date,
            Integer availableTickets
    );
}