package ticketflow.event_service.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import ticketflow.event_service.dto.EventRequest;
import ticketflow.event_service.dto.EventResponse;
import ticketflow.event_service.service.EventService;

import java.util.List;

@RestController
@RequestMapping("/api/events")
@Tag(
    name = "Gestion des événements",
    description = "Gestion du catalogue et du cycle de vie des événements TicketFlow"
)
public class EventController {

    private final EventService service;

    public EventController(EventService service) {
        this.service = service;
    }

    @Operation(
        summary = "Créer un événement",
        description = "Créer un événement avec le statut DRAFT."
    )
    @ApiResponses({
        @ApiResponse(
            responseCode = "201",
            description = "Événement créé avec succès",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = EventResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Données invalides",
            content = @Content
        )
    })
    @PostMapping
    public ResponseEntity<EventResponse> create(
            @Valid @RequestBody EventRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(service.create(request));
    }

    @Operation(
        summary = "Afficher tous les événements",
        description = "Consulter les événements de tous les statuts pour l'administration."
    )
    @ApiResponse(
        responseCode = "200",
        description = "Liste récupérée avec succès",
        useReturnTypeSchema = true
    )
    @GetMapping("/admin")
    public ResponseEntity<List<EventResponse>> getAll() {

        return ResponseEntity.ok(service.getAll());
    }

    @Operation(
        summary = "Consulter un événement en administration",
        description = "Consulter un événement quel que soit son statut."
    )
    @ApiResponses({
        @ApiResponse(
            responseCode = "200",
            description = "Événement trouvé",
            useReturnTypeSchema = true
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Événement introuvable",
            content = @Content
        )
    })
    @GetMapping("/admin/{id}")
    public ResponseEntity<EventResponse> getForAdmin(
            @Parameter(description = "Identifiant de l'événement", example = "3")
            @PathVariable Long id) {

        return ResponseEntity.ok(service.getForAdmin(id));
    }

    @Operation(
        summary = "Consulter le catalogue public",
        description = "Afficher les événements publiés, à venir et disposant de places."
    )
    @ApiResponse(
        responseCode = "200",
        description = "Catalogue récupéré avec succès",
        useReturnTypeSchema = true
    )
    @GetMapping
    public ResponseEntity<List<EventResponse>> getPublishedEvents() {

        return ResponseEntity.ok(service.getPublishedEvents());
    }

    @Operation(
        summary = "Consulter les détails d'un événement",
        description = "Rechercher un événement disponible par son identifiant."
    )
    @ApiResponses({
        @ApiResponse(
            responseCode = "200",
            description = "Événement trouvé",
            useReturnTypeSchema = true
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Événement introuvable ou indisponible",
            content = @Content
        )
    })
    @GetMapping("/{id}")
    public ResponseEntity<EventResponse> get(
            @Parameter(description = "Identifiant de l'événement", example = "3")
            @PathVariable Long id) {

        return ResponseEntity.ok(service.get(id));
    }

    @Operation(
        summary = "Modifier un événement",
        description = "Modifier les informations d'un événement non clôturé."
    )
    @ApiResponses({
        @ApiResponse(
            responseCode = "200",
            description = "Modification effectuée avec succès",
            useReturnTypeSchema = true
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Données invalides",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Événement introuvable",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "409",
            description = "Modification interdite",
            content = @Content
        )
    })
    @PutMapping("/{id}")
    public ResponseEntity<EventResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody EventRequest request) {

        return ResponseEntity.ok(service.update(id, request));
    }

    @Operation(
        summary = "Publier un événement",
        description = "Passer un événement du statut DRAFT au statut PUBLISHED."
    )
    @ApiResponses({
        @ApiResponse(
            responseCode = "200",
            description = "Événement publié avec succès",
            useReturnTypeSchema = true
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Date de l'événement dépassée",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Événement introuvable",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "409",
            description = "Publication impossible pour ce statut",
            content = @Content
        )
    })
    @PatchMapping("/{id}/publish")
    public ResponseEntity<EventResponse> publish(
            @PathVariable Long id) {

        return ResponseEntity.ok(service.publish(id));
    }

    @Operation(
        summary = "Clôturer un événement",
        description = "Fermer un événement publié et arrêter les nouvelles réservations."
    )
    @ApiResponses({
        @ApiResponse(
            responseCode = "200",
            description = "Événement clôturé avec succès",
            useReturnTypeSchema = true
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Événement introuvable",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "409",
            description = "Clôture impossible pour ce statut",
            content = @Content
        )
    })
    @PatchMapping("/{id}/close")
    public ResponseEntity<EventResponse> close(
            @PathVariable Long id) {

        return ResponseEntity.ok(service.close(id));
    }

    @Operation(
        summary = "Rechercher un événement",
        description = "Rechercher les événements disponibles par nom ou par lieu."
    )
    @ApiResponse(
        responseCode = "200",
        description = "Résultats de la recherche",
        useReturnTypeSchema = true
    )
    @GetMapping("/search")
    public ResponseEntity<List<EventResponse>> search(
            @Parameter(description = "Nom ou ville", example = "Casablanca")
            @RequestParam String keyword) {

        return ResponseEntity.ok(service.search(keyword));
    }

    @Operation(
        summary = "Vérifier la disponibilité des places",
        description = "Vérifier si la quantité demandée est disponible sans réserver de places."
    )
    @ApiResponses({
        @ApiResponse(
            responseCode = "200",
            description = "Résultat de disponibilité",
            useReturnTypeSchema = true
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Quantité invalide",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Événement introuvable",
            content = @Content
        )
    })
    @GetMapping("/{id}/availability")
    public ResponseEntity<Boolean> checkAvailability(
            @Parameter(example = "3")
            @PathVariable Long id,
            @Parameter(example = "5")
            @RequestParam int quantity) {

        return ResponseEntity.ok(
                service.checkAvailability(id, quantity)
        );
    }
}