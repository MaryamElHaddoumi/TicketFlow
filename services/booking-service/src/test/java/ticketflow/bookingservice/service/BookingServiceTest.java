package ticketflow.bookingservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import ticketflow.bookingservice.client.CustomerClient;
import ticketflow.bookingservice.client.EventClient;
import ticketflow.bookingservice.client.PaymentClient;
import ticketflow.bookingservice.config.BookingProperties;
import ticketflow.bookingservice.dto.*;
import ticketflow.bookingservice.entity.Booking;
import ticketflow.bookingservice.entity.BookingStatus;
import ticketflow.bookingservice.exception.*;
import ticketflow.bookingservice.outbox.OutboxEvent;
import ticketflow.bookingservice.outbox.OutboxRepository;
import ticketflow.bookingservice.repository.BookingRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Tests unitaires du BookingService.
 * Toutes les dépendances sont mockées — aucune base de données nécessaire.
 */
class BookingServiceTest {

    private BookingService     bookingService;
    private BookingRepository  bookingRepository;
    private OutboxRepository   outboxRepository;
    private EventClient        eventClient;
    private CustomerClient     customerClient;
    private PaymentClient      paymentClient;
    private BookingProperties  bookingProperties;

    @BeforeEach
    void setUp() {
        bookingRepository = mock(BookingRepository.class);
        outboxRepository  = mock(OutboxRepository.class);
        eventClient       = mock(EventClient.class);
        customerClient    = mock(CustomerClient.class);
        paymentClient     = mock(PaymentClient.class);
        bookingProperties = new BookingProperties();
        bookingProperties.setExpirationMinutes(15);
        bookingProperties.setRequireEventData(false); // Désactivé par défaut dans les tests unitaires

        bookingService = new BookingService(
                bookingRepository, outboxRepository,
                eventClient, customerClient, paymentClient,
                bookingProperties, new ObjectMapper());

        // Stubs par défaut
        when(customerClient.getById(1L)).thenReturn(new CustomerResponse(1L));
        when(eventClient.getById(1L)).thenReturn(new EventResponse(
                1L, "Concert", "Paris",
                LocalDateTime.now().plusDays(10).toInstant(java.time.ZoneOffset.UTC),
                new BigDecimal("50.00"), 100, 100));
        when(bookingRepository.findByIdempotencyKey(any())).thenReturn(Optional.empty());
        when(bookingRepository.countActiveSeats(any())).thenReturn(0);
        when(outboxRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // save() retourne l'entité avec un ID simulé
        when(bookingRepository.save(any())).thenAnswer(inv -> {
            Booking b = inv.getArgument(0);
            if (b.getId() == null) b.setId(1L);
            if (b.getCreatedAt() == null) b.setCreatedAt(LocalDateTime.now());
            return b;
        });
    }

    @Test
    void remoteHoldUsesEventInventoryExactlyOnce() {
        bookingProperties.setEventHolds(true);
        when(eventClient.hold(eq(1L), any())).thenAnswer(inv -> {
            EventClient.HoldRequest hold = inv.getArgument(1);
            assertEquals(2, hold.quantity());
            return new EventClient.Hold(hold.reservationId(), "HELD", java.time.Instant.now().plusSeconds(500));
        });
        assertEquals(BookingStatus.PENDING_PAYMENT, bookingService.createBooking(buildRequest()).getStatus());
        verify(bookingRepository, never()).countActiveSeats(any());
        verify(bookingRepository, never()).lockEvent(any());
        verify(eventClient).hold(eq(1L), any());
    }

    @Test
    void cancellationReleasesRemoteHold() {
        Booking booking = savedBooking();
        booking.setEventHoldId("hold");
        when(bookingRepository.findByIdWithLock(1L)).thenReturn(Optional.of(booking));
        bookingService.cancelBooking(1L);
        verify(eventClient).release(1L, "hold");
        verify(eventClient, never()).confirm(any(), any());
    }

    @Test
    void confirmationRequiresRemoteApproval() {
        Booking booking = savedBooking();
        booking.setEventHoldId("hold");
        when(bookingRepository.findByIdWithLock(1L)).thenReturn(Optional.of(booking));
        when(eventClient.confirm(1L, "hold")).thenReturn(new EventClient.Hold("hold", "EXPIRED", null));
        assertThrows(InvalidStatusTransitionException.class, () -> bookingService.confirmBooking(1L));
        assertEquals(BookingStatus.PENDING_PAYMENT, booking.getStatus());
        verify(outboxRepository, never()).save(any());
    }

    private BookingRequest buildRequest() {
        BookingRequest r = new BookingRequest();
        r.setCustomerId(1L);
        r.setEventId(1L);
        r.setQuantity(2);
        return r;
    }

    private Booking savedBooking() {
        Booking b = new Booking();
        b.setId(1L);
        b.setCustomerId(1L);
        b.setEventId(1L);
        b.setQuantity(2);
        b.setTotalPrice(new BigDecimal("100.00"));
        b.setStatus(BookingStatus.PENDING_PAYMENT);
        b.setCreatedAt(LocalDateTime.now());
        b.setExpiresAt(LocalDateTime.now().plusMinutes(15));
        b.setIdempotencyKey("test-key-1");
        return b;
    }

    // ══════════════════════════════════════════════════════════════════════════
    // Création
    // ══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("createBooking")
    class CreateBooking {

        @Test
        @DisplayName("Crée en PENDING_PAYMENT avec prix calculé")
        void creates_pending_with_price() {
            BookingResponse resp = bookingService.createBooking(buildRequest());

            assertNotNull(resp.getId());
            assertEquals(BookingStatus.PENDING_PAYMENT, resp.getStatus());
            assertEquals(new BigDecimal("100.00"), resp.getTotalPrice());
            verify(outboxRepository).save(any(OutboxEvent.class));
        }

        @Test
        @DisplayName("Idempotence : retourne la réservation existante sans dupliquer")
        void idempotence_returns_existing() {
            Booking existing = savedBooking();
            existing.setIdempotencyKey("my-key");
            BookingRequest req = buildRequest();
            req.setIdempotencyKey("my-key");
            when(bookingRepository.findByIdempotencyKey("my-key")).thenReturn(Optional.of(existing));

            BookingResponse resp = bookingService.createBooking(req);

            assertEquals(1L, resp.getId());
            verify(bookingRepository, never()).save(any());
            verify(outboxRepository, never()).save(any());
        }

        @Test
        @DisplayName("Lève InsufficientSeatsException si places insuffisantes")
        void throws_when_not_enough_seats() {
            when(eventClient.getById(1L)).thenReturn(new EventResponse(
                    1L, "Concert", "Paris", LocalDateTime.now().plusDays(1).toInstant(java.time.ZoneOffset.UTC),
                    new BigDecimal("50.00"), 10, 3));
            when(bookingRepository.countActiveSeats(1L)).thenReturn(2);

            BookingRequest req = buildRequest();
            req.setQuantity(5); // 5 > (3 - 2)

            assertThrows(InsufficientSeatsException.class,
                    () -> bookingService.createBooking(req));
        }

        @Test
        @DisplayName("Lève EventDataUnavailableException si price null et requireEventData=true")
        void throws_when_price_missing_and_required() {
            bookingProperties.setRequireEventData(true);
            when(eventClient.getById(1L)).thenReturn(
                    new EventResponse(1L, "Event", "Paris",
                            LocalDateTime.now().plusDays(1).toInstant(java.time.ZoneOffset.UTC), null, 50, 50));

            assertThrows(EventDataUnavailableException.class,
                    () -> bookingService.createBooking(buildRequest()));
        }

        @Test
        @DisplayName("Lève EventDataUnavailableException si availableTickets null et requireEventData=true")
        void throws_when_availability_missing_and_required() {
            bookingProperties.setRequireEventData(true);
            when(eventClient.getById(1L)).thenReturn(
                    new EventResponse(1L, "Event", "Paris",
                            LocalDateTime.now().plusDays(1).toInstant(java.time.ZoneOffset.UTC),
                            new BigDecimal("50.00"), 50, null));

            assertThrows(EventDataUnavailableException.class,
                    () -> bookingService.createBooking(buildRequest()));
        }

        @Test
        @DisplayName("Autorise si price null et requireEventData=false (mode dégradé)")
        void allows_degraded_mode_when_not_required() {
            bookingProperties.setRequireEventData(false);
            when(eventClient.getById(1L)).thenReturn(new EventResponse(1L));

            BookingResponse resp = bookingService.createBooking(buildRequest());

            assertEquals(BookingStatus.PENDING_PAYMENT, resp.getStatus());
            assertEquals(BigDecimal.ZERO, resp.getTotalPrice()); // 0 car price null
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // Lecture
    // ══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Lecture")
    class Read {

        @Test
        @DisplayName("getBookingById retourne la réservation")
        void getById_ok() {
            when(bookingRepository.findById(1L)).thenReturn(Optional.of(savedBooking()));
            assertEquals(1L, bookingService.getBookingById(1L).getId());
        }

        @Test
        @DisplayName("getBookingById lève BookingNotFoundException si absent")
        void getById_not_found() {
            when(bookingRepository.findById(999L)).thenReturn(Optional.empty());
            assertThrows(BookingNotFoundException.class,
                    () -> bookingService.getBookingById(999L));
        }

        @Test
        @DisplayName("getBookingsByCustomer filtre par customerId")
        void getByCustomer_ok() {
            when(bookingRepository.findByCustomerId(1L)).thenReturn(List.of(savedBooking()));
            assertEquals(1, bookingService.getBookingsByCustomer(1L).size());
        }

        @Test
        @DisplayName("getAllBookings retourne la liste complète")
        void getAll_ok() {
            when(bookingRepository.findAll()).thenReturn(List.of(savedBooking()));
            assertEquals(1, bookingService.getAllBookings().size());
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // Mise à jour
    // ══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("updateBooking")
    class Update {

        @Test
        @DisplayName("Met à jour quantité et recalcule le prix")
        void updates_ok() {
            Booking b = savedBooking();
            when(bookingRepository.findByIdWithLock(1L)).thenReturn(Optional.of(b));

            BookingRequest req = buildRequest();
            req.setQuantity(5);
            BookingResponse resp = bookingService.updateBooking(1L, req);

            assertEquals(5, resp.getQuantity());
            assertEquals(new BigDecimal("250.00"), resp.getTotalPrice());
        }

        @Test
        @DisplayName("Lève BookingNotModifiableException si statut CONFIRMED")
        void rejects_when_confirmed() {
            Booking b = savedBooking();
            b.setStatus(BookingStatus.CONFIRMED);
            when(bookingRepository.findByIdWithLock(1L)).thenReturn(Optional.of(b));

            assertThrows(BookingNotModifiableException.class,
                    () -> bookingService.updateBooking(1L, buildRequest()));
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // Paiement & Confirmation
    // ══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("initiatePayment")
    class Payment {

        @Test
        @DisplayName("SUCCESS → CONFIRMED + OutboxEvent")
        void success_confirms() {
            Booking b = savedBooking();
            when(bookingRepository.findByIdWithLock(1L)).thenReturn(Optional.of(b));
            PaymentResponse pr = new PaymentResponse();
            pr.setBookingId(b.getId());
            pr.setAmount(b.getTotalPrice());
            pr.setStatus("SUCCESS");
            when(paymentClient.initiatePayment(any(), any())).thenReturn(pr);

            BookingResponse resp = bookingService.initiatePayment(1L, "CARD");

            assertEquals(BookingStatus.CONFIRMED, resp.getStatus());
            verify(outboxRepository, atLeast(1)).save(any(OutboxEvent.class));
        }

        @Test
        @DisplayName("FAILED → PAYMENT_FAILED + OutboxEvent")
        void failed_marks_failed() {
            Booking b = savedBooking();
            when(bookingRepository.findByIdWithLock(1L)).thenReturn(Optional.of(b));
            PaymentResponse pr = new PaymentResponse();
            pr.setBookingId(b.getId());
            pr.setAmount(b.getTotalPrice());
            pr.setStatus("FAILED");
            when(paymentClient.initiatePayment(any(), any())).thenReturn(pr);

            BookingResponse resp = bookingService.initiatePayment(1L, "CARD");

            assertEquals(BookingStatus.PAYMENT_FAILED, resp.getStatus());
        }

        @Test
        @DisplayName("Lève InvalidStatusTransitionException si déjà CONFIRMED")
        void rejects_already_confirmed() {
            Booking b = savedBooking();
            b.setStatus(BookingStatus.CONFIRMED);
            when(bookingRepository.findByIdWithLock(1L)).thenReturn(Optional.of(b));

            assertThrows(InvalidStatusTransitionException.class,
                    () -> bookingService.initiatePayment(1L, "CARD"));
        }

        @Test
        @DisplayName("Expire la réservation si délai dépassé")
        void expires_if_time_passed() {
            Booking b = savedBooking();
            b.setExpiresAt(LocalDateTime.now().minusMinutes(1));
            when(bookingRepository.findByIdWithLock(1L)).thenReturn(Optional.of(b));

            assertThrows(InvalidStatusTransitionException.class,
                    () -> bookingService.initiatePayment(1L, "CARD"));
            assertEquals(BookingStatus.EXPIRED, b.getStatus());
        }
    }

    @Nested
    @DisplayName("confirmBooking")
    class Confirm {

        @Test
        @DisplayName("PENDING_PAYMENT → CONFIRMED")
        void confirms_ok() {
            Booking b = savedBooking();
            when(bookingRepository.findByIdWithLock(1L)).thenReturn(Optional.of(b));

            assertEquals(BookingStatus.CONFIRMED, bookingService.confirmBooking(1L).getStatus());
        }

        @Test
        @DisplayName("Lève InvalidStatusTransitionException si déjà CONFIRMED")
        void rejects_double_confirm() {
            Booking b = savedBooking();
            b.setStatus(BookingStatus.CONFIRMED);
            when(bookingRepository.findByIdWithLock(1L)).thenReturn(Optional.of(b));

            assertThrows(InvalidStatusTransitionException.class,
                    () -> bookingService.confirmBooking(1L));
        }

        @Test
        @DisplayName("Lève InvalidStatusTransitionException si CANCELLED")
        void rejects_confirm_cancelled() {
            Booking b = savedBooking();
            b.setStatus(BookingStatus.CANCELLED);
            when(bookingRepository.findByIdWithLock(1L)).thenReturn(Optional.of(b));

            assertThrows(InvalidStatusTransitionException.class,
                    () -> bookingService.confirmBooking(1L));
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // Annulation
    // ══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("cancelBooking")
    class Cancel {

        @Test
        @DisplayName("PENDING_PAYMENT → CANCELLED + OutboxEvent")
        void cancels_pending() {
            Booking b = savedBooking();
            when(bookingRepository.findByIdWithLock(1L)).thenReturn(Optional.of(b));

            BookingResponse resp = bookingService.cancelBooking(1L);

            assertEquals(BookingStatus.CANCELLED, resp.getStatus());
            verify(outboxRepository, atLeast(1)).save(any(OutboxEvent.class));
        }

        @Test
        @DisplayName("PAYMENT_FAILED → CANCELLED")
        void cancels_payment_failed() {
            Booking b = savedBooking();
            b.setStatus(BookingStatus.PAYMENT_FAILED);
            when(bookingRepository.findByIdWithLock(1L)).thenReturn(Optional.of(b));

            assertEquals(BookingStatus.CANCELLED, bookingService.cancelBooking(1L).getStatus());
        }

        @Test
        @DisplayName("Lève InvalidStatusTransitionException si déjà CANCELLED")
        void rejects_double_cancel() {
            Booking b = savedBooking();
            b.setStatus(BookingStatus.CANCELLED);
            when(bookingRepository.findByIdWithLock(1L)).thenReturn(Optional.of(b));

            assertThrows(InvalidStatusTransitionException.class,
                    () -> bookingService.cancelBooking(1L));
        }

        @Test
        @DisplayName("Lève InvalidStatusTransitionException si CONFIRMED (terminal)")
        void rejects_cancel_confirmed() {
            Booking b = savedBooking();
            b.setStatus(BookingStatus.CONFIRMED);
            when(bookingRepository.findByIdWithLock(1L)).thenReturn(Optional.of(b));

            assertThrows(InvalidStatusTransitionException.class,
                    () -> bookingService.cancelBooking(1L));
        }

        @Test
        @DisplayName("Lève InvalidStatusTransitionException si EXPIRED (terminal)")
        void rejects_cancel_expired() {
            Booking b = savedBooking();
            b.setStatus(BookingStatus.EXPIRED);
            when(bookingRepository.findByIdWithLock(1L)).thenReturn(Optional.of(b));

            assertThrows(InvalidStatusTransitionException.class,
                    () -> bookingService.cancelBooking(1L));
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // Expiration
    // ══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("expireBookings")
    class Expiration {

        @Test
        @DisplayName("Expire les réservations PENDING_PAYMENT dépassées")
        void expires_pending_bookings() {
            Booking b = savedBooking();
            b.setExpiresAt(LocalDateTime.now().minusMinutes(5));

            when(bookingRepository.findByStatusAndExpiresAtBefore(
                    eq(BookingStatus.PENDING_PAYMENT), any()))
                    .thenReturn(List.of(b));

            int count = bookingService.expireBookings();

            assertEquals(1, count);
            assertEquals(BookingStatus.EXPIRED, b.getStatus());
            verify(outboxRepository, atLeast(1)).save(any(OutboxEvent.class));
        }

        @Test
        @DisplayName("N'expire aucune réservation si aucune n'est dépassée")
        void no_expiration_when_none_due() {
            when(bookingRepository.findByStatusAndExpiresAtBefore(
                    any(), any())).thenReturn(List.of());

            assertEquals(0, bookingService.expireBookings());
            verify(bookingRepository, never()).save(any());
        }

        @Test
        @DisplayName("Expire plusieurs réservations en un seul appel")
        void expires_multiple() {
            Booking b1 = savedBooking();
            b1.setExpiresAt(LocalDateTime.now().minusMinutes(10));
            Booking b2 = savedBooking();
            b2.setId(2L);
            b2.setExpiresAt(LocalDateTime.now().minusMinutes(1));

            when(bookingRepository.findByStatusAndExpiresAtBefore(any(), any()))
                    .thenReturn(List.of(b1, b2));

            assertEquals(2, bookingService.expireBookings());
            assertEquals(BookingStatus.EXPIRED, b1.getStatus());
            assertEquals(BookingStatus.EXPIRED, b2.getStatus());
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // Suppression
    // ══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("deleteBooking")
    class Delete {

        @Test
        @DisplayName("Supprime une réservation existante")
        void deletes_ok() {
            when(bookingRepository.existsById(1L)).thenReturn(true);
            assertDoesNotThrow(() -> bookingService.deleteBooking(1L));
            verify(bookingRepository).deleteById(1L);
        }

        @Test
        @DisplayName("Lève BookingNotFoundException si absent")
        void throws_when_not_found() {
            when(bookingRepository.existsById(999L)).thenReturn(false);
            assertThrows(BookingNotFoundException.class,
                    () -> bookingService.deleteBooking(999L));
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // Machine à états
    // ══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Transitions de statuts (BookingStatus FSM)")
    class StatusTransitions {

        @Test
        @DisplayName("PENDING_PAYMENT peut transitionner vers tous les statuts cibles")
        void pending_allowed_transitions() {
            assertTrue(BookingStatus.PENDING_PAYMENT.canTransitionTo(BookingStatus.CONFIRMED));
            assertTrue(BookingStatus.PENDING_PAYMENT.canTransitionTo(BookingStatus.PAYMENT_FAILED));
            assertTrue(BookingStatus.PENDING_PAYMENT.canTransitionTo(BookingStatus.EXPIRED));
            assertTrue(BookingStatus.PENDING_PAYMENT.canTransitionTo(BookingStatus.CANCELLED));
        }

        @Test
        @DisplayName("PAYMENT_FAILED peut uniquement être annulé")
        void payment_failed_can_cancel() {
            assertTrue(BookingStatus.PAYMENT_FAILED.canTransitionTo(BookingStatus.CANCELLED));
            assertFalse(BookingStatus.PAYMENT_FAILED.canTransitionTo(BookingStatus.CONFIRMED));
        }

        @Test
        @DisplayName("CONFIRMED est terminal")
        void confirmed_is_terminal() {
            assertTrue(BookingStatus.CONFIRMED.isTerminal());
            assertFalse(BookingStatus.CONFIRMED.canTransitionTo(BookingStatus.CANCELLED));
        }

        @Test
        @DisplayName("EXPIRED est terminal")
        void expired_is_terminal() {
            assertTrue(BookingStatus.EXPIRED.isTerminal());
        }

        @Test
        @DisplayName("CANCELLED est terminal")
        void cancelled_is_terminal() {
            assertTrue(BookingStatus.CANCELLED.isTerminal());
        }
    }
}
