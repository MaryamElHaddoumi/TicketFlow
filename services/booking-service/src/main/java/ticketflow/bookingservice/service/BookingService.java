package ticketflow.bookingservice.service;

import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import ticketflow.bookingservice.client.EventClient;
import ticketflow.bookingservice.client.CustomerClient;
import ticketflow.bookingservice.dto.EventResponse;
import ticketflow.bookingservice.dto.CustomerResponse;
import ticketflow.bookingservice.dto.BookingRequest;
import ticketflow.bookingservice.dto.BookingResponse;
import ticketflow.bookingservice.entity.Booking;
import ticketflow.bookingservice.entity.BookingStatus;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class BookingService {

    private final EventClient eventClient;
    private final CustomerClient customerClient;

    private final Map<Long, Booking> bookings =
            new ConcurrentHashMap<>();

    private final AtomicLong idGenerator =
            new AtomicLong(1);

    public BookingService(
            EventClient eventClient,
            CustomerClient customerClient) {

        this.eventClient = eventClient;
        this.customerClient = customerClient;
    }

    // Vérifier un événement
    public EventResponse validateEvent(Long eventId) {
        return eventClient.getById(eventId);
    }

    // Vérifier un client
    public CustomerResponse validateCustomer(Long customerId) {
        return customerClient.getById(customerId);
    }

    // Créer une réservation
    public BookingResponse createBooking(BookingRequest request) {

        validateCustomer(request.getCustomerId());
        validateEvent(request.getEventId());

        Booking booking = new Booking();

        booking.setId(idGenerator.getAndIncrement());
        booking.setCustomerId(request.getCustomerId());
        booking.setEventId(request.getEventId());
        booking.setQuantity(request.getQuantity());
        booking.setStatus(BookingStatus.PENDING);

        bookings.put(booking.getId(), booking);

        return mapToResponse(booking);
    }

    // Afficher toutes les réservations
    public List<BookingResponse> getAllBookings() {

        return bookings.values()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Rechercher une réservation par ID
    public BookingResponse getBookingById(Long id) {

        return mapToResponse(findBooking(id));
    }

    // Afficher les réservations d'un client
    public List<BookingResponse> getBookingsByCustomer(
            Long customerId) {

        return bookings.values()
                .stream()
                .filter(booking ->
                        booking.getCustomerId().equals(customerId))
                .map(this::mapToResponse)
                .toList();
    }

    // Modifier une réservation
    public BookingResponse updateBooking(
            Long id, BookingRequest request) {

        Booking booking = findBooking(id);

        synchronized (booking) {

            if (booking.getStatus() != BookingStatus.PENDING) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "La réservation ne peut plus être modifiée"
                );
            }

            validateCustomer(request.getCustomerId());
            validateEvent(request.getEventId());

            booking.setCustomerId(request.getCustomerId());
            booking.setEventId(request.getEventId());
            booking.setQuantity(request.getQuantity());

            return mapToResponse(booking);
        }
    }

    // Confirmer une réservation
    public BookingResponse confirmBooking(Long id) {

        Booking booking = findBooking(id);

        synchronized (booking) {

            if (booking.getStatus() != BookingStatus.PENDING) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Seule une réservation en attente peut être confirmée"
                );
            }

            booking.setStatus(BookingStatus.CONFIRMED);

            return mapToResponse(booking);
        }
    }

    // Annuler une réservation
    public BookingResponse cancelBooking(Long id) {

        Booking booking = findBooking(id);

        synchronized (booking) {

            if (booking.getStatus() == BookingStatus.CANCELLED) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Cette réservation est déjà annulée"
                );
            }

            booking.setStatus(BookingStatus.CANCELLED);

            return mapToResponse(booking);
        }
    }

    // Supprimer une réservation
    public void deleteBooking(Long id) {

        if (bookings.remove(id) == null) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Réservation introuvable"
            );
        }
    }

    // Rechercher une réservation
    private Booking findBooking(Long id) {

        Booking booking = bookings.get(id);

        if (booking == null) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Réservation introuvable"
            );
        }

        return booking;
    }

    // Convertir Booking en BookingResponse
    private BookingResponse mapToResponse(Booking booking) {

        BookingResponse response = new BookingResponse();

        response.setId(booking.getId());
        response.setCustomerId(booking.getCustomerId());
        response.setEventId(booking.getEventId());
        response.setQuantity(booking.getQuantity());
        response.setBookingDate(booking.getBookingDate());
        response.setStatus(booking.getStatus());

        return response;
    }
}