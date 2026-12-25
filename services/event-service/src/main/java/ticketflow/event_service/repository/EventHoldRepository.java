package ticketflow.event_service.repository;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import ticketflow.event_service.entity.EventHold;
import ticketflow.event_service.entity.HoldStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface EventHoldRepository
        extends JpaRepository<EventHold, Long> {

    Optional<EventHold> findByReservationId(
            UUID reservationId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT h FROM EventHold h
        WHERE h.reservationId = :reservationId
    """)
    Optional<EventHold> findByReservationIdForUpdate(
            @Param("reservationId") UUID reservationId
    );

    List<EventHold> findByEvent_Id(Long eventId);

    List<EventHold> findByStatus(HoldStatus status);

    List<EventHold> findByStatusAndExpiresAtLessThanEqual(
            HoldStatus status,
            Instant now
    );

    boolean existsByReservationId(UUID reservationId);
    @Query("""
    SELECT h FROM EventHold h
    JOIN FETCH h.event
    WHERE h.status = :status
    AND h.expiresAt <= :now
""")
List<EventHold> findExpiredHolds(
        @Param("status") HoldStatus status,
        @Param("now") Instant now
);
}