package ticketflow.bookingservice.repository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import ticketflow.bookingservice.entity.Booking;
import ticketflow.bookingservice.entity.BookingStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class BookingRepositoryTest {

    @Autowired
    BookingRepository repo;

    private Booking save(BookingStatus status, Long eventId,
                         int qty, LocalDateTime expiresAt, String iKey) {
        Booking b = new Booking();
        b.setCustomerId(1L);
        b.setEventId(eventId);
        b.setQuantity(qty);
        b.setTotalPrice(new BigDecimal("100.00"));
        b.setStatus(status);
        b.setExpiresAt(expiresAt);
        b.setIdempotencyKey(iKey);
        return repo.save(b);
    }

    @Test
    @DisplayName("findByCustomerId renvoie les réservations du client")
    void findByCustomerId() {
        save(BookingStatus.PENDING_PAYMENT, 1L, 2,
                LocalDateTime.now().plusMinutes(15), "k1");
        save(BookingStatus.CONFIRMED, 2L, 1,
                null, "k2");

        List<Booking> list = repo.findByCustomerId(1L);
        assertThat(list).hasSize(2);
    }

    @Test
    @DisplayName("findByIdempotencyKey retrouve la bonne réservation")
    void findByIdempotencyKey() {
        save(BookingStatus.PENDING_PAYMENT, 1L, 1,
                LocalDateTime.now().plusMinutes(10), "unique-key");

        Optional<Booking> found = repo.findByIdempotencyKey("unique-key");
        assertThat(found).isPresent();
        assertThat(found.get().getIdempotencyKey()).isEqualTo("unique-key");
    }

    @Test
    @DisplayName("findByStatusAndExpiresAtBefore retrouve les réservations expirées")
    void findExpired() {
        save(BookingStatus.PENDING_PAYMENT, 1L, 1,
                LocalDateTime.now().minusMinutes(1), "expired-key");
        save(BookingStatus.PENDING_PAYMENT, 2L, 1,
                LocalDateTime.now().plusMinutes(10), "valid-key");

        List<Booking> expired = repo.findByStatusAndExpiresAtBefore(
                BookingStatus.PENDING_PAYMENT, LocalDateTime.now());

        assertThat(expired).hasSize(1);
        assertThat(expired.get(0).getIdempotencyKey()).isEqualTo("expired-key");
    }

    @Test
    @DisplayName("countActiveSeats compte PENDING_PAYMENT + CONFIRMED seulement")
    void countActiveSeats() {
        save(BookingStatus.PENDING_PAYMENT, 1L, 3,
                LocalDateTime.now().plusMinutes(15), "k-a");
        save(BookingStatus.CONFIRMED, 1L, 2, null, "k-b");
        save(BookingStatus.CANCELLED, 1L, 5, null, "k-c");
        save(BookingStatus.EXPIRED,   1L, 1, null, "k-d");

        int active = repo.countActiveSeats(1L);
        assertThat(active).isEqualTo(5); // 3 + 2 seulement
    }

    @Test
    @DisplayName("findByIdWithLock retrouve la réservation")
    void findByIdWithLock() {
        Booking b = save(BookingStatus.PENDING_PAYMENT, 1L, 1,
                LocalDateTime.now().plusMinutes(15), "lock-key");

        Optional<Booking> found = repo.findByIdWithLock(b.getId());
        assertThat(found).isPresent();
    }
}
