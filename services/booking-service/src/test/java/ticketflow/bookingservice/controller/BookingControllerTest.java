package ticketflow.bookingservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import ticketflow.bookingservice.dto.BookingRequest;
import ticketflow.bookingservice.dto.BookingResponse;
import ticketflow.bookingservice.entity.BookingStatus;
import ticketflow.bookingservice.exception.BookingNotFoundException;
import ticketflow.bookingservice.exception.InsufficientSeatsException;
import ticketflow.bookingservice.service.BookingService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(BookingController.class)
class BookingControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockitoBean BookingService bookingService;

    private BookingResponse sampleResponse() {
        BookingResponse r = new BookingResponse();
        r.setId(1L);
        r.setCustomerId(1L);
        r.setEventId(1L);
        r.setQuantity(2);
        r.setTotalPrice(new BigDecimal("100.00"));
        r.setStatus(BookingStatus.PENDING_PAYMENT);
        r.setCreatedAt(LocalDateTime.now());
        return r;
    }

    private BookingRequest sampleRequest() {
        BookingRequest r = new BookingRequest();
        r.setCustomerId(1L);
        r.setEventId(1L);
        r.setQuantity(2);
        return r;
    }

    // ─── POST /api/bookings ───────────────────────────────────────────────────

    @Test
    @DisplayName("POST /api/bookings → 201 Created")
    void testCreate201() throws Exception {
        when(bookingService.createBooking(any())).thenReturn(sampleResponse());

        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sampleRequest())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"));
    }

    @Test
    @DisplayName("POST /api/bookings → 400 si payload invalide")
    void testCreate400() throws Exception {
        BookingRequest bad = new BookingRequest(); // quantité manquante

        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bad)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /api/bookings → 409 si places insuffisantes")
    void testCreate409() throws Exception {
        when(bookingService.createBooking(any()))
                .thenThrow(new InsufficientSeatsException(1L, 10, 2));

        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sampleRequest())))
                .andExpect(status().isConflict());
    }

    // ─── GET /api/bookings ────────────────────────────────────────────────────

    @Test
    @DisplayName("GET /api/bookings → 200 liste")
    void testGetAll() throws Exception {
        when(bookingService.getAllBookings()).thenReturn(List.of(sampleResponse()));

        mockMvc.perform(get("/api/bookings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    // ─── GET /api/bookings/{id} ───────────────────────────────────────────────

    @Test
    @DisplayName("GET /api/bookings/1 → 200")
    void testGetById200() throws Exception {
        when(bookingService.getBookingById(1L)).thenReturn(sampleResponse());

        mockMvc.perform(get("/api/bookings/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @DisplayName("GET /api/bookings/999 → 404")
    void testGetById404() throws Exception {
        when(bookingService.getBookingById(999L))
                .thenThrow(new BookingNotFoundException(999L));

        mockMvc.perform(get("/api/bookings/999"))
                .andExpect(status().isNotFound());
    }

    // ─── GET /api/bookings/customer/{id} ─────────────────────────────────────

    @Test
    @DisplayName("GET /api/bookings/customer/1 → 200")
    void testGetByCustomer() throws Exception {
        when(bookingService.getBookingsByCustomer(1L))
                .thenReturn(List.of(sampleResponse()));

        mockMvc.perform(get("/api/bookings/customer/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    // ─── PUT /api/bookings/{id} ───────────────────────────────────────────────

    @Test
    @DisplayName("PUT /api/bookings/1 → 200")
    void testUpdate200() throws Exception {
        when(bookingService.updateBooking(eq(1L), any())).thenReturn(sampleResponse());

        mockMvc.perform(put("/api/bookings/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sampleRequest())))
                .andExpect(status().isOk());
    }

    // ─── PATCH /api/bookings/{id}/pay ─────────────────────────────────────────

    @Test
    @DisplayName("PATCH /api/bookings/1/pay → 200 CONFIRMED")
    void testPay200() throws Exception {
        BookingResponse confirmed = sampleResponse();
        confirmed.setStatus(BookingStatus.CONFIRMED);
        when(bookingService.initiatePayment(1L, "CARD")).thenReturn(confirmed);

        mockMvc.perform(patch("/api/bookings/1/pay")
                        .param("paymentMethod", "CARD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    // ─── PATCH /api/bookings/{id}/confirm ────────────────────────────────────

    @Test
    @DisplayName("PATCH /api/bookings/1/confirm → 200")
    void testConfirm200() throws Exception {
        BookingResponse confirmed = sampleResponse();
        confirmed.setStatus(BookingStatus.CONFIRMED);
        when(bookingService.confirmBooking(1L)).thenReturn(confirmed);

        mockMvc.perform(patch("/api/bookings/1/confirm"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    // ─── PATCH /api/bookings/{id}/cancel ─────────────────────────────────────

    @Test
    @DisplayName("PATCH /api/bookings/1/cancel → 200 CANCELLED")
    void testCancel200() throws Exception {
        BookingResponse cancelled = sampleResponse();
        cancelled.setStatus(BookingStatus.CANCELLED);
        when(bookingService.cancelBooking(1L)).thenReturn(cancelled);

        mockMvc.perform(patch("/api/bookings/1/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    // ─── DELETE /api/bookings/{id} ────────────────────────────────────────────

    @Test
    @DisplayName("DELETE /api/bookings/1 → 204")
    void testDelete204() throws Exception {
        doNothing().when(bookingService).deleteBooking(1L);

        mockMvc.perform(delete("/api/bookings/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("DELETE /api/bookings/999 → 404")
    void testDelete404() throws Exception {
        doThrow(new BookingNotFoundException(999L))
                .when(bookingService).deleteBooking(999L);

        mockMvc.perform(delete("/api/bookings/999"))
                .andExpect(status().isNotFound());
    }
}
