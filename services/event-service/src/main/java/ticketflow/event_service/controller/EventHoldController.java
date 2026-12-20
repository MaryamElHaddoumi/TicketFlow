package ticketflow.event_service.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import ticketflow.event_service.dto.HoldRequest;
import ticketflow.event_service.dto.HoldResponse;
import ticketflow.event_service.entity.HoldStatus;
import ticketflow.event_service.service.EventHoldService;

import java.util.UUID;

@RestController
@RequestMapping("/api/events")
@Tag(
    name = "Gestion des places",
    description = "Blocage temporaire, confirmation et libération des places"
)
public class EventHoldController {

    private final EventHoldService holdService;

    public EventHoldController(EventHoldService holdService) {
        this.holdService = holdService;
    }

    @Operation(
        summary = "Bloquer temporairement des places",
        description = "Réserver des places pendant une durée limitée."
    )
    @PostMapping("/{id}/hold")
    public ResponseEntity<HoldResponse> hold(
            @PathVariable Long id,
            @Valid @RequestBody HoldRequest request) {

        HoldResponse response = holdService.hold(id, request);

        return ResponseEntity.ok(response);
    }

    @Operation(
        summary = "Confirmer les places",
        description = "Confirmer une réservation après validation du paiement."
    )
    @PostMapping("/{id}/confirm")
    public ResponseEntity<HoldResponse> confirm(
            @PathVariable Long id,
            @RequestParam UUID reservationId) {

        HoldResponse response =
                holdService.confirm(id, reservationId);

        if (response.status() == HoldStatus.EXPIRED) {
            return ResponseEntity.status(409).body(response);
        }

        return ResponseEntity.ok(response);
    }

    @Operation(
        summary = "Libérer les places",
        description = "Restituer les places après annulation ou échec du paiement."
    )
    @PostMapping("/{id}/release")
    public ResponseEntity<HoldResponse> release(
            @PathVariable Long id,
            @RequestParam UUID reservationId) {

        return ResponseEntity.ok(
                holdService.release(id, reservationId)
        );
    }
}