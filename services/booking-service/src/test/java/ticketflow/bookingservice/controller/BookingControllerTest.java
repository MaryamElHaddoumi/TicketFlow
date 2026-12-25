package ticketflow.bookingservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import ticketflow.bookingservice.dto.BookingRequest;
import ticketflow.bookingservice.dto.BookingResponse;
import ticketflow.bookingservice.entity.BookingStatus;
import ticketflow.bookingservice.exception.*;
import ticketflow.bookingservice.service.BookingService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests de la couche contrôleur avec MockMvc (sans base de données).
 * Le BookingService est entièrement mocké.
 */
@WebMvcTest(BookingController.class)
class BookingControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockitoBean BookingService bookingService;

    // ── Helpers ───────────────────────────────────────────────────────────────

    private BookingResponse sampleResponse() {
        BookingResponse r = new BookingResponse();
        r.setId(1L);
        r.setCustomerId(1L);
        r.setEventId(1L);
        r.setQuantity(2);
        r.setTotalPrice(new BigDecimal("100.00"));
        r.setStatus(BookingStatus.PENDING_PAYMENT);
        r.setCreatedAt(LocalDateTime.now());
        r.setIdempotencyKey("test-key");
        return r;
    }

    private BookingRequest sampleRequest() {
        BookingRequest r = new BookingRequest();
        r.setCustomerId(1L);
        r.setEventId(1L);
        r.setQuantity(2);
        return r;
    }

    // ══════════════════════════════════════════════════════════════════════════
    // POST /api/bookings
    // ══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("POST /api/bookings")
    class CreateEndpoint {

        @Test
        @DisplayName("→ 201 Created avec réservation PENDING_PAYMENT")
        void testCreate201() throws Exception {
            when(bookingService.createBooking(any())).thenReturn(sampleResponse());

            mockMvc.perform(post("/api/bookings")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(sampleRequest())))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"))
                    .andExpect(jsonPath("$.totalPrice").value(100.00));
        }

        @Test
        @DisplayName("→ 400 si payload invalide (quantité manquante)")
        void testCreate400() throws Exception {
            BookingRequest bad = new BookingRequest();
            mockMvc.perform(post("/api/bookings")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(bad)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors").exists());
        }

        @Test
        @DisplayName("→ 409 si places insuffisantes")
        void testCreate409Seats() throws Exception {
            when(bookingService.createBooking(any()))
                    .thenThrow(new InsufficientSeatsException(1L, 10, 2));

            mockMvc.perform(post("/api/bookings")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(sampleRequest())))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").exists());
        }

        @Test
        @DisplayName("→ 422 si event-service ne retourne pas le prix")
        void testCreate422EventData() throws Exception {
            when(bookingService.createBooking(any()))
                    .thenThrow(new EventDataUnavailableException(1L, "price"));

            mockMvc.perform(post("/api/bookings")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(sampleRequest())))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.message").exists());
        }

        @Test
        @DisplayName("→ 404 si client introuvable")
        void testCreate404Customer() throws Exception {
            when(bookingService.createBooking(any()))
                    .thenThrow(new feign.FeignException.NotFound("Customer not found",
                            feign.Request.create(feign.Request.HttpMethod.GET, "/api/customers/999",
                                    java.util.Collections.emptyMap(), null, null, null),
                            null, null));

            mockMvc.perform(post("/api/bookings")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(sampleRequest())))
                    .andExpect(status().isNotFound());
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // GET /api/bookings
    // ══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("GET /api/bookings")
    class GetAllEndpoint {

        @Test
        @DisplayName("→ 200 avec liste de réservations")
        void testGetAll() throws Exception {
            when(bookingService.getAllBookings()).thenReturn(List.of(sampleResponse()));

            mockMvc.perform(get("/api/bookings"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].id").value(1));
        }

        @Test
        @DisplayName("→ 200 avec liste vide")
        void testGetAllEmpty() throws Exception {
            when(bookingService.getAllBookings()).thenReturn(List.of());

            mockMvc.perform(get("/api/bookings"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(0));
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // GET /api/bookings/{id}
    // ══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("GET /api/bookings/{id}")
    class GetByIdEndpoint {

        @Test
        @DisplayName("→ 200 avec la réservation")
        void testGetById200() throws Exception {
            when(bookingService.getBookingById(1L)).thenReturn(sampleResponse());

            mockMvc.perform(get("/api/bookings/1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"));
        }

        @Test
        @DisplayName("→ 404 si réservation inexistante")
        void testGetById404() throws Exception {
            when(bookingService.getBookingById(999L))
                    .thenThrow(new BookingNotFoundException(999L));

            mockMvc.perform(get("/api/bookings/999"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").exists());
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // GET /api/bookings/customer/{customerId}
    // ══════════════════════════════════════════════════════════════════════════

    @Test
    @DisplayName("GET /api/bookings/customer/1 → 200")
    void testGetByCustomer() throws Exception {
        when(bookingService.getBookingsByCustomer(1L)).thenReturn(List.of(sampleResponse()));

        mockMvc.perform(get("/api/bookings/customer/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    // ══════════════════════════════════════════════════════════════════════════
    // PUT /api/bookings/{id}
    // ══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("PUT /api/bookings/{id}")
    class UpdateEndpoint {

        @Test
        @DisplayName("→ 200 mise à jour réussie")
        void testUpdate200() throws Exception {
            when(bookingService.updateBooking(eq(1L), any())).thenReturn(sampleResponse());

            mockMvc.perform(put("/api/bookings/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(sampleRequest())))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("→ 409 si statut incompatible")
        void testUpdate409() throws Exception {
            when(bookingService.updateBooking(eq(1L), any()))
                    .thenThrow(new BookingNotModifiableException(1L, BookingStatus.CONFIRMED));

            mockMvc.perform(put("/api/bookings/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(sampleRequest())))
                    .andExpect(status().isConflict());
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // PATCH /api/bookings/{id}/pay
    // ══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("PATCH /api/bookings/{id}/pay")
    class PayEndpoint {

        @Test
        @DisplayName("→ 200 CONFIRMED après paiement réussi")
        void testPay200Confirmed() throws Exception {
            BookingResponse confirmed = sampleResponse();
            confirmed.setStatus(BookingStatus.CONFIRMED);
            when(bookingService.initiatePayment(1L, "CARD")).thenReturn(confirmed);

            mockMvc.perform(patch("/api/bookings/1/pay")
                            .param("paymentMethod", "CARD"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("CONFIRMED"));
        }

        @Test
        @DisplayName("→ 200 PAYMENT_FAILED si paiement échoué")
        void testPay200Failed() throws Exception {
            BookingResponse failed = sampleResponse();
            failed.setStatus(BookingStatus.PAYMENT_FAILED);
            when(bookingService.initiatePayment(1L, "CARD")).thenReturn(failed);

            mockMvc.perform(patch("/api/bookings/1/pay")
                            .param("paymentMethod", "CARD"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("PAYMENT_FAILED"));
        }

        @Test
        @DisplayName("→ 409 si déjà CONFIRMED (pas de double confirmation)")
        void testPay409AlreadyConfirmed() throws Exception {
            when(bookingService.initiatePayment(eq(1L), any()))
                    .thenThrow(new InvalidStatusTransitionException(
                            "Paiement impossible : statut actuel CONFIRMED."));

            mockMvc.perform(patch("/api/bookings/1/pay")
                            .param("paymentMethod", "CARD"))
                    .andExpect(status().isConflict());
        }

        @Test
        @DisplayName("→ 409 si réservation expirée")
        void testPay409Expired() throws Exception {
            when(bookingService.initiatePayment(eq(1L), any()))
                    .thenThrow(new InvalidStatusTransitionException(
                            "La réservation 1 a expiré."));

            mockMvc.perform(patch("/api/bookings/1/pay")
                            .param("paymentMethod", "CARD"))
                    .andExpect(status().isConflict());
        }

        @Test
        @DisplayName("→ 503 si payment-service indisponible (circuit ouvert)")
        void testPay503Unavailable() throws Exception {
            io.github.resilience4j.circuitbreaker.CircuitBreaker cb =
                    io.github.resilience4j.circuitbreaker.CircuitBreaker.ofDefaults("payment-service");
            when(bookingService.initiatePayment(eq(1L), any()))
                    .thenThrow(io.github.resilience4j.circuitbreaker.CallNotPermittedException
                            .createCallNotPermittedException(cb));

            mockMvc.perform(patch("/api/bookings/1/pay")
                            .param("paymentMethod", "CARD"))
                    .andExpect(status().isServiceUnavailable());
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // PATCH /api/bookings/{id}/confirm
    // ══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("PATCH /api/bookings/{id}/confirm")
    class ConfirmEndpoint {

        @Test
        @DisplayName("→ 200 CONFIRMED (callback webhook)")
        void testConfirm200() throws Exception {
            BookingResponse confirmed = sampleResponse();
            confirmed.setStatus(BookingStatus.CONFIRMED);
            when(bookingService.confirmBooking(1L)).thenReturn(confirmed);

            mockMvc.perform(patch("/api/bookings/1/confirm"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("CONFIRMED"));
        }

        @Test
        @DisplayName("→ 409 si déjà CONFIRMED")
        void testConfirm409() throws Exception {
            when(bookingService.confirmBooking(1L))
                    .thenThrow(new InvalidStatusTransitionException(
                            1L, BookingStatus.CONFIRMED, BookingStatus.CONFIRMED));

            mockMvc.perform(patch("/api/bookings/1/confirm"))
                    .andExpect(status().isConflict());
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // PATCH /api/bookings/{id}/cancel
    // ══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("PATCH /api/bookings/{id}/cancel")
    class CancelEndpoint {

        @Test
        @DisplayName("→ 200 CANCELLED")
        void testCancel200() throws Exception {
            BookingResponse cancelled = sampleResponse();
            cancelled.setStatus(BookingStatus.CANCELLED);
            when(bookingService.cancelBooking(1L)).thenReturn(cancelled);

            mockMvc.perform(patch("/api/bookings/1/cancel"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("CANCELLED"));
        }

        @Test
        @DisplayName("→ 409 si CONFIRMED (terminal, annulation impossible)")
        void testCancel409Confirmed() throws Exception {
            when(bookingService.cancelBooking(1L))
                    .thenThrow(new InvalidStatusTransitionException(
                            1L, BookingStatus.CONFIRMED, BookingStatus.CANCELLED));

            mockMvc.perform(patch("/api/bookings/1/cancel"))
                    .andExpect(status().isConflict());
        }

        @Test
        @DisplayName("→ 409 si déjà CANCELLED")
        void testCancel409AlreadyCancelled() throws Exception {
            when(bookingService.cancelBooking(1L))
                    .thenThrow(new InvalidStatusTransitionException(
                            1L, BookingStatus.CANCELLED, BookingStatus.CANCELLED));

            mockMvc.perform(patch("/api/bookings/1/cancel"))
                    .andExpect(status().isConflict());
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // DELETE /api/bookings/{id}
    // ══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("DELETE /api/bookings/{id}")
    class DeleteEndpoint {

        @Test
        @DisplayName("→ 204 No Content")
        void testDelete204() throws Exception {
            doNothing().when(bookingService).deleteBooking(1L);

            mockMvc.perform(delete("/api/bookings/1"))
                    .andExpect(status().isNoContent());
        }

        @Test
        @DisplayName("→ 404 si réservation inexistante")
        void testDelete404() throws Exception {
            doThrow(new BookingNotFoundException(999L))
                    .when(bookingService).deleteBooking(999L);

            mockMvc.perform(delete("/api/bookings/999"))
                    .andExpect(status().isNotFound());
        }
    }
}
