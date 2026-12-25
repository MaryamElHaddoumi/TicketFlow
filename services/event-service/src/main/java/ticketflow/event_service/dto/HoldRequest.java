package ticketflow.event_service.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record HoldRequest(

        @NotNull(
            message = "L'identifiant de réservation est obligatoire"
        )
        UUID reservationId,

        @NotNull(
            message = "La quantité est obligatoire"
        )
        @Positive(
            message = "La quantité doit être supérieure à zéro"
        )
        Integer quantity

) {
}