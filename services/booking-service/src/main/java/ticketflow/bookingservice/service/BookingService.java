package ticketflow.bookingservice.service;

import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ticketflow.bookingservice.client.EventClient;
import ticketflow.bookingservice.client.CustomerClient;
import ticketflow.bookingservice.dto.BookingRequest;
import ticketflow.bookingservice.dto.BookingResponse;
import ticketflow.bookingservice.dto.CustomerResponse;
import ticketflow.bookingservice.dto.EventResponse;
import ticketflow.bookingservice.entity.Booking;
import ticketflow.bookingservice.entity.BookingStatus;
import ticketflow.bookingservice.repository.BookingRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class BookingService {

    private final BookingRepository repository;
    private final EventClient eventClient;
    private final CustomerClient customerClient;

    public BookingService(BookingRepository repository,
                          EventClient eventClient,
                          CustomerClient customerClient) {
        this.repository     = repository;
        this.eventClient    = eventClient;
        this.customerClient = customerClient;
    }

    // ── Lecture ──────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public EventResponse validateEvent(Long eventId) {
        return eventClient.getById(eventId);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getAllBookings() {
        return repository.findAll().stream()
                .map(this::mapToResponse).toList();
    }

    @Transactional(readOnly = true)
    public BookingResponse getBookingById(Long id) {
        return mapToResponse(findBooking(id));
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getBookingsByCustomer(Long customerId) {
        return repository.findByCustomerIdOrderByCreatedAtDesc(customerId)
                .stream().map(this::mapToResponse).toList();
    }

    // ── Écriture ─────────────────────────────────────────────────────────

    public BookingResponse createBooking(BookingRequest request) {

        // Vérifier que le client existe
        try {
            customerClient.getById(request.getCustomerId());
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Customer not found: " + request.getCustomerId());
        }

        // Vérifier que l'événement est disponible
        EventResponse event = eventClient.getById(request.getEventId());

        if (!"PUBLISHED".equalsIgnoreCase(event.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Event is not available for booking");
        }

        Boolean available = eventClient.checkAvailability(
                request.getEventId(), request.getQuantity());

        if (Boolean.FALSE.equals(available)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Not enough seats available");
        }

        // Calculer le prix
        BigDecimal unitPrice  = event.getPrice() != null
                ? event.getPrice() : BigDecimal.ZERO;
        BigDecimal totalPrice = unitPrice.multiply(
                BigDecimal.valueOf(request.getQuantity()));

        Booking booking = new Booking();
        booking.setCustomerId(request.getCustomerId());
        booking.setEventId(request.getEventId());
        booking.setQuantity(request.getQuantity());
        booking.setUnitPrice(unitPrice);
        booking.setTotalPrice(totalPrice);
        booking.setStatus(BookingStatus.PENDING);

        return mapToResponse(repository.save(booking));
    }

    public BookingResponse updateBooking(Long id, BookingRequest request) {
        Booking booking = findBooking(id);

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Only PENDING bookings can be updated");
        }

        booking.setCustomerId(request.getCustomerId());
        booking.setEventId(request.getEventId());
        booking.setQuantity(request.getQuantity());
        return mapToResponse(repository.save(booking));
    }

    public BookingResponse confirmBooking(Long id) {
        Booking booking = findBooking(id);

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Only PENDING bookings can be confirmed");
        }

        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setExpiresAt(null);
        return mapToResponse(repository.save(booking));
    }

    public BookingResponse cancelBooking(Long id) {
        Booking booking = findBooking(id);

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Booking is already cancelled");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        return mapToResponse(repository.save(booking));
    }

    public void deleteBooking(Long id) {
        if (!repository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Booking not found: " + id);
        }
        repository.deleteById(id);
    }

    // ── Expiration automatique (toutes les minutes) ───────────────────────

    @Scheduled(fixedDelay = 60_000)
    public void expireStaleBookings() {
        List<Booking> expired = repository.findByStatusAndExpiresAtBefore(
                BookingStatus.PENDING, LocalDateTime.now());
        expired.forEach(b -> {
            b.setStatus(BookingStatus.CANCELLED);
            repository.save(b);
        });
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    private Booking findBooking(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Booking not found: " + id));
    }

    private BookingResponse mapToResponse(Booking b) {
        BookingResponse r = new BookingResponse();
        r.setId(b.getId());
        r.setCustomerId(b.getCustomerId());
        r.setEventId(b.getEventId());
        r.setQuantity(b.getQuantity());
        r.setUnitPrice(b.getUnitPrice());
        r.setTotalPrice(b.getTotalPrice());
        r.setBookingDate(b.getBookingDate());
        r.setExpiresAt(b.getExpiresAt());
        r.setStatus(b.getStatus());
        return r;
    }
}
