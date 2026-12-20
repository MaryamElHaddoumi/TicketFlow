package ticketflow.bookingservice.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import ticketflow.bookingservice.client.CustomerClient;
import ticketflow.bookingservice.client.EventClient;
import ticketflow.bookingservice.dto.BookingRequest;
import ticketflow.bookingservice.dto.BookingResponse;
import ticketflow.bookingservice.dto.CustomerResponse;
import ticketflow.bookingservice.dto.EventResponse;
import ticketflow.bookingservice.entity.BookingStatus;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BookingServiceTest {

    private BookingService bookingService;
    private EventClient eventClient;
    private CustomerClient customerClient;

    @BeforeEach
    void setUp() {

        eventClient = mock(EventClient.class);
        customerClient = mock(CustomerClient.class);

        bookingService = new BookingService(
                eventClient, customerClient
        );

        when(eventClient.getById(1L))
                .thenReturn(new EventResponse(1L, "Test Event", "Casablanca", null, 100, null, "PUBLISHED"));

        when(customerClient.getById(1L))
                .thenReturn(new CustomerResponse(1L));
    }

    private BookingRequest createRequest() {

        BookingRequest request = new BookingRequest();

        request.setCustomerId(1L);
        request.setEventId(1L);
        request.setQuantity(2);

        return request;
    }

    // Test de création
    @Test
    void testCreateBooking() {

        BookingResponse response =
                bookingService.createBooking(createRequest());

        assertNotNull(response.getId());
        assertEquals(1L, response.getCustomerId());
        assertEquals(1L, response.getEventId());
        assertEquals(2, response.getQuantity());
        assertEquals(BookingStatus.PENDING,
                response.getStatus());

        verify(customerClient).getById(1L);
        verify(eventClient).getById(1L);
    }

    // Test d'affichage
    @Test
    void testGetAllBookings() {

        bookingService.createBooking(createRequest());

        assertEquals(1,
                bookingService.getAllBookings().size());
    }

    // Test de recherche
    @Test
    void testGetBookingById() {

        BookingResponse booking =
                bookingService.createBooking(createRequest());

        BookingResponse result =
                bookingService.getBookingById(booking.getId());

        assertEquals(booking.getId(), result.getId());
    }

    // Test de recherche par client
    @Test
    void testGetBookingsByCustomer() {

        bookingService.createBooking(createRequest());

        assertEquals(1,
                bookingService.getBookingsByCustomer(1L).size());
    }

    // Test de modification
    @Test
    void testUpdateBooking() {

        BookingResponse booking =
                bookingService.createBooking(createRequest());

        BookingRequest request = createRequest();
        request.setQuantity(5);

        BookingResponse updated =
                bookingService.updateBooking(
                        booking.getId(), request
                );

        assertEquals(5, updated.getQuantity());
    }

    // Test de confirmation
    @Test
    void testConfirmBooking() {

        BookingResponse booking =
                bookingService.createBooking(createRequest());

        BookingResponse confirmed =
                bookingService.confirmBooking(booking.getId());

        assertEquals(BookingStatus.CONFIRMED,
                confirmed.getStatus());
    }

    // Test d'annulation
    @Test
    void testCancelBooking() {

        BookingResponse booking =
                bookingService.createBooking(createRequest());

        BookingResponse cancelled =
                bookingService.cancelBooking(booking.getId());

        assertEquals(BookingStatus.CANCELLED,
                cancelled.getStatus());
    }

    // Test de suppression
    @Test
    void testDeleteBooking() {

        BookingResponse booking =
                bookingService.createBooking(createRequest());

        bookingService.deleteBooking(booking.getId());

        assertTrue(bookingService.getAllBookings().isEmpty());
    }

    // Test d'une réservation inexistante
    @Test
    void testBookingNotFound() {

        assertThrows(
                ResponseStatusException.class,
                () -> bookingService.getBookingById(999L)
        );
    }

    // Test de modification après confirmation
    @Test
    void testUpdateConfirmedBooking() {

        BookingResponse booking =
                bookingService.createBooking(createRequest());

        bookingService.confirmBooking(booking.getId());

        assertThrows(
                ResponseStatusException.class,
                () -> bookingService.updateBooking(
                        booking.getId(), createRequest()
                )
        );
    }
}