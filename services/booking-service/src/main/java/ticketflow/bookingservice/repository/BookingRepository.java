package ticketflow.bookingservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import ticketflow.bookingservice.entity.Booking;
import ticketflow.bookingservice.entity.BookingStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByCustomerId(Long customerId);

    List<Booking> findByEventId(Long eventId);

    Optional<Booking> findByIdempotencyKey(String idempotencyKey);

    /** Used by the expiration scheduler. */
    @org.springframework.data.jpa.repository.Modifying
    @Query(value = "INSERT INTO booking_event_lock(event_id) VALUES (:id) ON DUPLICATE KEY UPDATE event_id = :id", nativeQuery = true)
    void lockEvent(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Booking> findByStatusAndExpiresAtBefore(BookingStatus status, LocalDateTime dateTime);

    /** Pessimistic write lock to prevent double-booking. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Booking b WHERE b.id = :id")
    Optional<Booking> findByIdWithLock(@Param("id") Long id);

    /** Count active seats for an event (PENDING_PAYMENT + CONFIRMED). */
    @Query("SELECT COALESCE(SUM(b.quantity), 0) FROM Booking b " +
           "WHERE b.eventId = :eventId " +
           "AND b.status IN (ticketflow.bookingservice.entity.BookingStatus.PENDING_PAYMENT, " +
           "                  ticketflow.bookingservice.entity.BookingStatus.CONFIRMED)")
    Integer countActiveSeats(@Param("eventId") Long eventId);
}
