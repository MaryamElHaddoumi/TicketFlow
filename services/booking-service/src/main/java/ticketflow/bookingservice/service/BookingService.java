package ticketflow.bookingservice.service;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import ticketflow.bookingservice.client.EventClient;
import ticketflow.bookingservice.dto.EventResponse;
import ticketflow.bookingservice.dto.BookingRequest;
import ticketflow.bookingservice.dto.BookingResponse;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class BookingService {

    private final EventClient eventClient;

    private final Map<Long, BookingResponse> bookings =
            new ConcurrentHashMap<>();

    private final AtomicLong counter = new AtomicLong(0);

    public BookingService(EventClient eventClient) {
        this.eventClient = eventClient;
    }

    // Ancienne fonctionnalite
    public EventResponse validateEvent(Long eventId) {
        return eventClient.getById(eventId);
    }

    // Creer une reservation
    public BookingResponse create(
            BookingRequest request, String customerId) {

        if (request.eventId() == null ||
            request.eventId() <= 0 ||
            request.quantity() == null ||
            request.quantity() <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid booking request");
        }

        validateEvent(request.eventId());

        Long id = counter.incrementAndGet();

        BookingResponse booking = new BookingResponse(
                id,
                request.eventId(),
                customerId,
                request.quantity(),
                "CONFIRMED"
        );

        bookings.put(id, booking);

        return booking;
    }

    // Consulter toutes les reservations
    public List<BookingResponse> getAll() {
        return List.copyOf(bookings.values());
    }

    // Annuler une reservation
    public void cancel(
            Long id, String customerId, boolean isAdmin) {

        bookings.compute(id, (key, booking) -> {

            if (booking == null) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Booking not found");
            }

            if (!isAdmin &&
                !booking.customerId().equals(customerId)) {

                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Access denied");
            }

            return new BookingResponse(
                    booking.id(),
                    booking.eventId(),
                    booking.customerId(),
                    booking.quantity(),
                    "CANCELLED"
            );
        });
    }
}