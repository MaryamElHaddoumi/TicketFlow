package ticketflow.bookingservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import ticketflow.bookingservice.entity.Booking;
import ticketflow.bookingservice.entity.BookingStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(description = "Représentation d'une réservation")
public class BookingResponse {

    @Schema(description = "Identifiant unique")
    private Long id;

    @Schema(description = "Identifiant du client")
    private Long customerId;

    @Schema(description = "Identifiant de l'événement")
    private Long eventId;

    @Schema(description = "Nombre de places réservées")
    private Integer quantity;

    @Schema(description = "Prix total calculé automatiquement")
    private BigDecimal totalPrice;

    @Schema(description = "Statut de la réservation")
    private BookingStatus status;

    @Schema(description = "Date de création")
    private LocalDateTime createdAt;

    @Schema(description = "Date d'expiration (si PENDING_PAYMENT)")
    private LocalDateTime expiresAt;

    @Schema(description = "Clé d'idempotence")
    private String idempotencyKey;

    public BookingResponse() {}

    public static BookingResponse from(Booking b) {
        BookingResponse r = new BookingResponse();
        r.id             = b.getId();
        r.customerId     = b.getCustomerId();
        r.eventId        = b.getEventId();
        r.quantity       = b.getQuantity();
        r.totalPrice     = b.getTotalPrice();
        r.status         = b.getStatus();
        r.createdAt      = b.getCreatedAt();
        r.expiresAt      = b.getExpiresAt();
        r.idempotencyKey = b.getIdempotencyKey();
        return r;
    }

    // --- Getters & Setters ---

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }

    public Long getEventId() { return eventId; }
    public void setEventId(Long eventId) { this.eventId = eventId; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public BigDecimal getTotalPrice() { return totalPrice; }
    public void setTotalPrice(BigDecimal totalPrice) { this.totalPrice = totalPrice; }

    public BookingStatus getStatus() { return status; }
    public void setStatus(BookingStatus status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }

    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
}
