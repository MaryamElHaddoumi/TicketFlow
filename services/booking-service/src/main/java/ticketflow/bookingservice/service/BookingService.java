package ticketflow.bookingservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ticketflow.bookingservice.client.EventClient;
import ticketflow.bookingservice.dto.BookingRequest;
import ticketflow.bookingservice.dto.BookingResponse;
import ticketflow.bookingservice.dto.EventResponse;
import ticketflow.bookingservice.entity.Booking;
import ticketflow.bookingservice.entity.BookingStatus;
import ticketflow.bookingservice.repository.BookingRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class BookingService {

    private static final int HOLD_MINUTES = 15;

    private final BookingRepository repo;
    private final EventClient eventClient;

    // Créer une réservation (vérification + blocage des places atomique)
    public BookingResponse create(BookingRequest req) {
        EventResponse event = eventClient.getById(req.eventId());

        if (!"PUBLISHED".equalsIgnoreCase(event.status())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Event is not available for booking");
        }
        if (event.availableSeats() < req.quantity()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Not enough seats available");
        }

        // Bloque les places dans event-service
        eventClient.reserveSeats(req.eventId(), req.quantity());

        BigDecimal total = event.price().multiply(BigDecimal.valueOf(req.quantity()));

        Booking booking = Booking.builder()
                .customerId(req.customerId())
                .eventId(req.eventId())
                .quantity(req.quantity())
                .unitPrice(event.price())
                .totalPrice(total)
                .status(BookingStatus.PENDING_PAYMENT)
                .expiresAt(LocalDateTime.now().plusMinutes(HOLD_MINUTES))
                .build();

        return BookingResponse.from(repo.save(booking));
    }

    // Consulter une réservation
    @Transactional(readOnly = true)
    public BookingResponse get(Long id) {
        return BookingResponse.from(findById(id));
    }

    // Mes réservations (par customerId)
    @Transactional(readOnly = true)
    public List<BookingResponse> getByCustomer(Long customerId) {
        return repo.findByCustomerIdOrderByCreatedAtDesc(customerId)
                .stream().map(BookingResponse::from).toList();
    }

    // Toutes les réservations (admin)
    @Transactional(readOnly = true)
    public List<BookingResponse> getAll() {
        return repo.findAll().stream().map(BookingResponse::from).toList();
    }

    // Confirmer après paiement réussi
    public BookingResponse confirm(Long id) {
        Booking booking = findById(id);
        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Booking cannot be confirmed in status: " + booking.getStatus());
        }
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setExpiresAt(null);
        return BookingResponse.from(repo.save(booking));
    }

    // Annuler une réservation et restituer les places
    public BookingResponse cancel(Long id) {
        Booking booking = findById(id);
        if (booking.getStatus() == BookingStatus.CANCELLED ||
            booking.getStatus() == BookingStatus.EXPIRED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Booking is already cancelled or expired");
        }
        booking.setStatus(BookingStatus.CANCELLED);
        repo.save(booking);
        eventClient.releaseSeats(booking.getEventId(), booking.getQuantity());
        return BookingResponse.from(booking);
    }

    // Expiration automatique toutes les minutes
    @Scheduled(fixedDelay = 60_000)
    public void expireStaleBookings() {
        List<Booking> expired = repo.findByStatusAndExpiresAtBefore(
                BookingStatus.PENDING_PAYMENT, LocalDateTime.now());

        for (Booking b : expired) {
            b.setStatus(BookingStatus.EXPIRED);
            repo.save(b);
            try {
                eventClient.releaseSeats(b.getEventId(), b.getQuantity());
            } catch (Exception ignored) {
                // best-effort release
            }
        }
    }

    private Booking findById(Long id) {
        return repo.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found: " + id));
    }
}
