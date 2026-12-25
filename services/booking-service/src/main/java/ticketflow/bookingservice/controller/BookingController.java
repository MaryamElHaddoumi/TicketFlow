package ticketflow.bookingservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import ticketflow.bookingservice.dto.BookingRequest;
import ticketflow.bookingservice.dto.BookingResponse;
import ticketflow.bookingservice.service.BookingService;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@Tag(name = "Bookings", description = "Gestion des réservations TicketFlow")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    // ─── Créer ───────────────────────────────────────────────────────────────

    @Operation(summary = "Créer une réservation",
               description = "Crée une réservation en statut PENDING_PAYMENT. "
                           + "Vérifie le client, l'événement et la disponibilité. "
                           + "Calcule le prix total automatiquement.")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Réservation créée"),
        @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content),
        @ApiResponse(responseCode = "404", description = "Client ou événement introuvable", content = @Content),
        @ApiResponse(responseCode = "409", description = "Places insuffisantes", content = @Content),
        @ApiResponse(responseCode = "503", description = "Microservice indisponible", content = @Content)
    })
    @PostMapping
    public ResponseEntity<BookingResponse> createBooking(
            @Valid @RequestBody BookingRequest request) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(bookingService.createBooking(request));
    }

    // ─── Lire tout ───────────────────────────────────────────────────────────

    @Operation(summary = "Lister toutes les réservations")
    @GetMapping
    public List<BookingResponse> getAllBookings() {
        return bookingService.getAllBookings();
    }

    // ─── Lire par ID ─────────────────────────────────────────────────────────

    @Operation(summary = "Obtenir une réservation par son ID")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Réservation trouvée"),
        @ApiResponse(responseCode = "404", description = "Réservation introuvable", content = @Content)
    })
    @GetMapping("/{id}")
    public BookingResponse getBookingById(
            @Parameter(description = "ID de la réservation") @PathVariable Long id) {
        return bookingService.getBookingById(id);
    }

    // ─── Lire par client ─────────────────────────────────────────────────────

    @Operation(summary = "Lister les réservations d'un client")
    @GetMapping("/customer/{customerId}")
    public List<BookingResponse> getBookingsByCustomer(
            @Parameter(description = "ID du client") @PathVariable Long customerId) {
        return bookingService.getBookingsByCustomer(customerId);
    }

    // ─── Mettre à jour ───────────────────────────────────────────────────────

    @Operation(summary = "Modifier une réservation",
               description = "Mise à jour autorisée uniquement en statut PENDING_PAYMENT.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Réservation mise à jour"),
        @ApiResponse(responseCode = "404", description = "Réservation introuvable", content = @Content),
        @ApiResponse(responseCode = "409", description = "Statut incompatible ou places insuffisantes", content = @Content)
    })
    @PutMapping("/{id}")
    public BookingResponse updateBooking(
            @PathVariable Long id,
            @Valid @RequestBody BookingRequest request) {
        return bookingService.updateBooking(id, request);
    }

    // ─── Payer ───────────────────────────────────────────────────────────────

    @Operation(summary = "Initier le paiement d'une réservation",
               description = "Appelle payment-service. Si SUCCESS → CONFIRMED. "
                           + "Si FAILED → PAYMENT_FAILED. Si payment-service indisponible → reste PENDING_PAYMENT.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Statut mis à jour après paiement"),
        @ApiResponse(responseCode = "404", description = "Réservation introuvable", content = @Content),
        @ApiResponse(responseCode = "409", description = "Statut incompatible", content = @Content),
        @ApiResponse(responseCode = "503", description = "payment-service indisponible", content = @Content)
    })
    @PatchMapping("/{id}/pay")
    public BookingResponse initiatePayment(
            @PathVariable Long id,
            @RequestParam(defaultValue = "CARD") String paymentMethod) {
        return bookingService.initiatePayment(id, paymentMethod);
    }

    // ─── Confirmer ───────────────────────────────────────────────────────────

    @Operation(summary = "Confirmer une réservation",
               description = "Endpoint interne / callback. Confirme directement sans appeler payment-service.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Réservation confirmée"),
        @ApiResponse(responseCode = "404", description = "Réservation introuvable", content = @Content),
        @ApiResponse(responseCode = "409", description = "Statut incompatible", content = @Content)
    })
    @PatchMapping("/{id}/confirm")
    public BookingResponse confirmBooking(@PathVariable Long id) {
        return bookingService.confirmBooking(id);
    }

    // ─── Annuler ─────────────────────────────────────────────────────────────

    @Operation(summary = "Annuler une réservation")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Réservation annulée"),
        @ApiResponse(responseCode = "404", description = "Réservation introuvable", content = @Content),
        @ApiResponse(responseCode = "409", description = "Réservation déjà annulée ou expirée", content = @Content)
    })
    @PatchMapping("/{id}/cancel")
    public BookingResponse cancelBooking(@PathVariable Long id) {
        return bookingService.cancelBooking(id);
    }

    // ─── Supprimer ───────────────────────────────────────────────────────────

    @Operation(summary = "Supprimer une réservation")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Réservation supprimée"),
        @ApiResponse(responseCode = "404", description = "Réservation introuvable", content = @Content)
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBooking(@PathVariable Long id) {
        bookingService.deleteBooking(id);
        return ResponseEntity.noContent().build();
    }
}
