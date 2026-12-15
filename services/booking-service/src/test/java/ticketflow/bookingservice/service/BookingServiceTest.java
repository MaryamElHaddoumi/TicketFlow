package ticketflow.bookingservice.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ticketflow.bookingservice.client.CustomerClient;
import ticketflow.bookingservice.client.EventClient;
import ticketflow.bookingservice.client.PaymentClient;
import ticketflow.bookingservice.config.BookingProperties;
import ticketflow.bookingservice.dto.*;
import ticketflow.bookingservice.entity.BookingStatus;
import ticketflow.bookingservice.exception.*;
import ticketflow.bookingservice.repository.BookingRepository;

import java.math.BigDecimal;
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
    private EventClient        eventClient;
    private CustomerClient     customerClient;
    private PaymentClient      paymentClient;
    private BookingProperties  bookingProperties;

    @BeforeEach
    void setUp() {
        bookingRepository = mock(BookingRepository.class);
        eventClient       = mock(EventClient.class);
        customerClient    = mock(CustomerClient.class);
        paymentClient     = mock(PaymentClient.class);
        bookingProperties = new BookingProperties();
        bookingProperties.setExpirationMinutes(15);

        bookingService = new BookingService(
                bookingRepository, eventClient,
                customerClient, paymentClient, bookingProperties);

        // Stubs par défaut
        when(customerClient.getById(1L))
                .thenReturn(new CustomerResponse(1L));

        when(eventClient.getById(1L))
                .thenReturn(new EventResponse(
                        1L, "Concert", "Paris",
                        java.time.LocalDateTime.now().plusDays(10),
                        new BigDecimal("50.00"), 100, 100));

        when(bookingRepository.findByIdempotencyKey(any()))
                .thenReturn(Optional.empty());

        when(bookingRepository.countActiveSeats(any()))
                .thenReturn(0);

        // save() retourne l'entité passée avec un ID simulé
        when(bookingRepository.save(any())).thenAnswer(inv -> {
            ticketflow.bookingservice.entity.Booking b =
                    inv.getArgument(0);
            if (b.getId() == null) b.setId(1L);
            if (b.getCreatedAt() == null)
                b.setCreatedAt(java.time.LocalDateTime.now());
            return b;
        });
    }

    private BookingRequest buildRequest() {
        BookingRequest r = new BookingRequest();
        r.setCustomerId(1L);
        r.setEventId(1L);
        r.setQuantity(2);
        return r;
    }

    // ─── Création ────────────────────────────────────────────────────────────

    @Test
    @DisplayName("createBooking : crée en PENDING_PAYMENT avec prix calculé")
    void testCreateBooking() {
        BookingResponse resp = bookingService.createBooking(buildRequest());

        assertNotNull(resp.getId());
        assertEquals(1L, resp.getCustomerId());
        assertEquals(1L, resp.getEventId());
        assertEquals(2, resp.getQuantity());
        assertEquals(BookingStatus.PENDING_PAYMENT, resp.getStatus());
        assertEquals(new BigDecimal("100.00"), resp.getTotalPrice());
        verify(customerClient).getById(1L);
        verify(eventClient).getById(1L);
        verify(bookingRepository).save(any());
    }

    @Test
    @DisplayName("createBooking : idempotence — retourne la réservation existante")
    void testIdempotence() {
        ticketflow.bookingservice.entity.Booking existing =
                new ticketflow.bookingservice.entity.Booking();
        existing.setId(99L);
        existing.setCustomerId(1L);
        existing.setEventId(1L);
        existing.setQuantity(2);
        existing.setTotalPrice(new BigDecimal("100.00"));
        existing.setStatus(BookingStatus.PENDING_PAYMENT);
        existing.setCreatedAt(java.time.LocalDateTime.now());
        existing.setIdempotencyKey("my-key");

        BookingRequest req = buildRequest();
        req.setIdempotencyKey("my-key");

        when(bookingRepository.findByIdempotencyKey("my-key"))
                .thenReturn(Optional.of(existing));

        BookingResponse resp = bookingService.createBooking(req);

        assertEquals(99L, resp.getId());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    @DisplayName("createBooking : lève InsufficientSeatsException si places insuffisantes")
    void testInsufficientSeats() {
        when(eventClient.getById(1L)).thenReturn(
                new EventResponse(1L, "Concert", "Paris",
                        java.time.LocalDateTime.now().plusDays(1),
                        new BigDecimal("50.00"), 10, 3));
        when(bookingRepository.countActiveSeats(1L)).thenReturn(2);

        BookingRequest req = buildRequest();
        req.setQuantity(5);  // 5 > (3 - 2) = 1 disponible

        assertThrows(InsufficientSeatsException.class,
                () -> bookingService.createBooking(req));
    }

    // ─── Lecture ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("getBookingById : retourne la réservation")
    void testGetBookingById() {
        ticketflow.bookingservice.entity.Booking b = savedBooking();
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(b));

        BookingResponse resp = bookingService.getBookingById(1L);
        assertEquals(1L, resp.getId());
    }

    @Test
    @DisplayName("getBookingById : lève BookingNotFoundException si absent")
    void testGetBookingByIdNotFound() {
        when(bookingRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(BookingNotFoundException.class,
                () -> bookingService.getBookingById(999L));
    }

    @Test
    @DisplayName("getBookingsByCustomer : filtre par customerId")
    void testGetBookingsByCustomer() {
        ticketflow.bookingservice.entity.Booking b = savedBooking();
        when(bookingRepository.findByCustomerId(1L))
                .thenReturn(java.util.List.of(b));

        assertEquals(1, bookingService.getBookingsByCustomer(1L).size());
    }

    // ─── Mise à jour ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("updateBooking : met à jour quantité et recalcule le prix")
    void testUpdateBooking() {
        ticketflow.bookingservice.entity.Booking b = savedBooking();
        when(bookingRepository.findByIdWithLock(1L)).thenReturn(Optional.of(b));

        BookingRequest req = buildRequest();
        req.setQuantity(5);

        BookingResponse resp = bookingService.updateBooking(1L, req);
        assertEquals(5, resp.getQuantity());
        assertEquals(new BigDecimal("250.00"), resp.getTotalPrice());
    }

    @Test
    @DisplayName("updateBooking : lève BookingNotModifiableException si CONFIRMED")
    void testUpdateConfirmedBooking() {
        ticketflow.bookingservice.entity.Booking b = savedBooking();
        b.setStatus(BookingStatus.CONFIRMED);
        when(bookingRepository.findByIdWithLock(1L)).thenReturn(Optional.of(b));

        assertThrows(BookingNotModifiableException.class,
                () -> bookingService.updateBooking(1L, buildRequest()));
    }

    // ─── Paiement ────────────────────────────────────────────────────────────

    @Test
    @DisplayName("initiatePayment : SUCCESS → CONFIRMED")
    void testPaymentSuccess() {
        ticketflow.bookingservice.entity.Booking b = savedBooking();
        when(bookingRepository.findByIdWithLock(1L)).thenReturn(Optional.of(b));

        PaymentResponse pr = new PaymentResponse();
        pr.setStatus("SUCCESS");
        when(paymentClient.initiatePayment(any())).thenReturn(pr);

        BookingResponse resp = bookingService.initiatePayment(1L, "CARD");
        assertEquals(BookingStatus.CONFIRMED, resp.getStatus());
    }

    @Test
    @DisplayName("initiatePayment : FAILED → PAYMENT_FAILED")
    void testPaymentFailed() {
        ticketflow.bookingservice.entity.Booking b = savedBooking();
        when(bookingRepository.findByIdWithLock(1L)).thenReturn(Optional.of(b));

        PaymentResponse pr = new PaymentResponse();
        pr.setStatus("FAILED");
        when(paymentClient.initiatePayment(any())).thenReturn(pr);

        BookingResponse resp = bookingService.initiatePayment(1L, "CARD");
        assertEquals(BookingStatus.PAYMENT_FAILED, resp.getStatus());
    }

    @Test
    @DisplayName("initiatePayment : réservation expirée → lève BookingNotModifiableException")
    void testPaymentOnExpiredBooking() {
        ticketflow.bookingservice.entity.Booking b = savedBooking();
        b.setExpiresAt(java.time.LocalDateTime.now().minusMinutes(1));
        when(bookingRepository.findByIdWithLock(1L)).thenReturn(Optional.of(b));

        assertThrows(BookingNotModifiableException.class,
                () -> bookingService.initiatePayment(1L, "CARD"));
    }

    // ─── Confirmation ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("confirmBooking : PENDING_PAYMENT → CONFIRMED")
    void testConfirmBooking() {
        ticketflow.bookingservice.entity.Booking b = savedBooking();
        when(bookingRepository.findByIdWithLock(1L)).thenReturn(Optional.of(b));

        BookingResponse resp = bookingService.confirmBooking(1L);
        assertEquals(BookingStatus.CONFIRMED, resp.getStatus());
    }

    @Test
    @DisplayName("confirmBooking : lève exception si déjà CONFIRMED")
    void testConfirmAlreadyConfirmed() {
        ticketflow.bookingservice.entity.Booking b = savedBooking();
        b.setStatus(BookingStatus.CONFIRMED);
        when(bookingRepository.findByIdWithLock(1L)).thenReturn(Optional.of(b));

        assertThrows(BookingNotModifiableException.class,
                () -> bookingService.confirmBooking(1L));
    }

    // ─── Annulation ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("cancelBooking : PENDING_PAYMENT → CANCELLED")
    void testCancelBooking() {
        ticketflow.bookingservice.entity.Booking b = savedBooking();
        when(bookingRepository.findByIdWithLock(1L)).thenReturn(Optional.of(b));

        BookingResponse resp = bookingService.cancelBooking(1L);
        assertEquals(BookingStatus.CANCELLED, resp.getStatus());
    }

    @Test
    @DisplayName("cancelBooking : lève exception si déjà CANCELLED")
    void testCancelAlreadyCancelled() {
        ticketflow.bookingservice.entity.Booking b = savedBooking();
        b.setStatus(BookingStatus.CANCELLED);
        when(bookingRepository.findByIdWithLock(1L)).thenReturn(Optional.of(b));

        assertThrows(BookingNotModifiableException.class,
                () -> bookingService.cancelBooking(1L));
    }

    // ─── Expiration ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("expireBookings : expire les réservations dépassées")
    void testExpireBookings() {
        ticketflow.bookingservice.entity.Booking b = savedBooking();
        b.setExpiresAt(java.time.LocalDateTime.now().minusMinutes(5));

        when(bookingRepository.findByStatusAndExpiresAtBefore(
                eq(BookingStatus.PENDING_PAYMENT), any()))
                .thenReturn(java.util.List.of(b));

        int count = bookingService.expireBookings();
        assertEquals(1, count);
        assertEquals(BookingStatus.EXPIRED, b.getStatus());
    }

    // ─── Suppression ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("deleteBooking : supprime une réservation existante")
    void testDeleteBooking() {
        when(bookingRepository.existsById(1L)).thenReturn(true);
        assertDoesNotThrow(() -> bookingService.deleteBooking(1L));
        verify(bookingRepository).deleteById(1L);
    }

    @Test
    @DisplayName("deleteBooking : lève BookingNotFoundException si absent")
    void testDeleteNotFound() {
        when(bookingRepository.existsById(999L)).thenReturn(false);
        assertThrows(BookingNotFoundException.class,
                () -> bookingService.deleteBooking(999L));
    }

    // ─── Utilitaire ───────────────────────────────────────────────────────────

    private ticketflow.bookingservice.entity.Booking savedBooking() {
        ticketflow.bookingservice.entity.Booking b =
                new ticketflow.bookingservice.entity.Booking();
        b.setId(1L);
        b.setCustomerId(1L);
        b.setEventId(1L);
        b.setQuantity(2);
        b.setTotalPrice(new BigDecimal("100.00"));
        b.setStatus(BookingStatus.PENDING_PAYMENT);
        b.setCreatedAt(java.time.LocalDateTime.now());
        b.setExpiresAt(java.time.LocalDateTime.now().plusMinutes(15));
        b.setIdempotencyKey("test-key-1");
        return b;
    }
}
