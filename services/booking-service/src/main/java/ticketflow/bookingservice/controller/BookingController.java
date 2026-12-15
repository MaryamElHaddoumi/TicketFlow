package ticketflow.bookingservice.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import ticketflow.bookingservice.dto.BookingRequest;
import ticketflow.bookingservice.dto.BookingResponse;
import ticketflow.bookingservice.dto.EventResponse;
import ticketflow.bookingservice.service.BookingService;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    // Vérifier un événement
    @GetMapping("/validate/{eventId}")
    public EventResponse validateEvent(
            @PathVariable Long eventId) {

        return bookingService.validateEvent(eventId);
    }

    // Créer une réservation
    @PostMapping
    public ResponseEntity<BookingResponse> createBooking(
            @Valid @RequestBody BookingRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(bookingService.createBooking(request));
    }

    // Afficher toutes les réservations
    @GetMapping
    public List<BookingResponse> getAllBookings() {

        return bookingService.getAllBookings();
    }

    // Rechercher une réservation par ID
    @GetMapping("/{id}")
    public BookingResponse getBookingById(
            @PathVariable Long id) {

        return bookingService.getBookingById(id);
    }

    // Afficher les réservations d'un client
    @GetMapping("/customer/{customerId}")
    public List<BookingResponse> getBookingsByCustomer(
            @PathVariable Long customerId) {

        return bookingService.getBookingsByCustomer(customerId);
    }

    // Modifier une réservation
    @PutMapping("/{id}")
    public BookingResponse updateBooking(
            @PathVariable Long id,
            @Valid @RequestBody BookingRequest request) {

        return bookingService.updateBooking(id, request);
    }

    // Confirmer une réservation
    @PatchMapping("/{id}/confirm")
    public BookingResponse confirmBooking(
            @PathVariable Long id) {

        return bookingService.confirmBooking(id);
    }

    // Annuler une réservation
    @PatchMapping("/{id}/cancel")
    public BookingResponse cancelBooking(
            @PathVariable Long id) {

        return bookingService.cancelBooking(id);
    }

    // Supprimer une réservation
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBooking(
            @PathVariable Long id) {

        bookingService.deleteBooking(id);

        return ResponseEntity.noContent().build();
    }
}