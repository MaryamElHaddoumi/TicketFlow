package ticketflow.bookingservice.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.access.prepost.PreAuthorize;

import ticketflow.bookingservice.dto.EventResponse;
import ticketflow.bookingservice.dto.BookingRequest;
import ticketflow.bookingservice.dto.BookingResponse;
import ticketflow.bookingservice.service.BookingService;

import java.util.List;
import java.util.Map;
import java.util.Collection;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    // Ancienne fonctionnalite
    @GetMapping("/validate/{eventId}")
    public EventResponse validateEvent(
            @PathVariable Long eventId) {

        return bookingService.validateEvent(eventId);
    }

    // Creer une reservation
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CUSTOMER')")
    public BookingResponse create(
            @RequestBody BookingRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return bookingService.create(
                request,
                jwt.getSubject()
        );
    }

    // Consulter toutes les reservations
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<BookingResponse> getAll() {
        return bookingService.getAll();
    }

    // Annuler une reservation
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public void cancel(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt) {

        bookingService.cancel(
                id,
                jwt.getSubject(),
                isAdmin(jwt)
        );
    }

    // Verifier le role ADMIN
    private boolean isAdmin(Jwt jwt) {

        Map<String, Object> realm =
                jwt.getClaim("realm_access");

        return realm != null
                && realm.get("roles") instanceof Collection<?> roles
                && roles.contains("ADMIN");
    }
}