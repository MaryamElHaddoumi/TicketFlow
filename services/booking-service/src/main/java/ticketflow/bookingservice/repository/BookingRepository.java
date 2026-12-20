package ticketflow.bookingservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ticketflow.bookingservice.entity.Booking;
import ticketflow.bookingservice.entity.BookingStatus;

import java.time.LocalDateTime;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    List<Booking> findByEventId(Long eventId);

    // Pour l'expiration des réservations temporaires
    List<Booking> findByStatusAndExpiresAtBefore(BookingStatus status, LocalDateTime now);
}
