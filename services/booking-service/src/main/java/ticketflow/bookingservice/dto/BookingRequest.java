package ticketflow.bookingservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Schema(description = "Payload de création ou de mise à jour d'une réservation")
public class BookingRequest {

    @Schema(description = "Identifiant du client", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "customerId est obligatoire")
    @Positive(message = "customerId doit être positif")
    private Long customerId;

    @Schema(description = "Identifiant de l'événement", example = "2", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "eventId est obligatoire")
    @Positive(message = "eventId doit être positif")
    private Long eventId;

    @Schema(description = "Nombre de places", example = "2", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "quantity est obligatoire")
    @Positive(message = "quantity doit être positif")
    private Integer quantity;

    /**
     * Clé d'idempotence fournie par le client pour éviter les doublons.
     * Si absente, le service en génère une automatiquement.
     */
    @Schema(description = "Clé d'idempotence (optionnelle)", example = "uuid-abc-123")
    @jakarta.validation.constraints.Size(max = 64)
    private String idempotencyKey;

    public BookingRequest() {}

    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }

    public Long getEventId() { return eventId; }
    public void setEventId(Long eventId) { this.eventId = eventId; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
}
