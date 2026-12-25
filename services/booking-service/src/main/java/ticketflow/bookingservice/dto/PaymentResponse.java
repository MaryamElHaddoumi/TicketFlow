package ticketflow.bookingservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Réponse renvoyée par le payment-service.
 * Champs alignés sur le schéma SQL TicketFlow_Payment.sql.
 */
@Schema(description = "Résultat d'un paiement retourné par le payment-service")
public class PaymentResponse {

    @Schema(description = "Identifiant du paiement")
    private Long id;

    @Schema(description = "Identifiant de la réservation")
    private Long bookingId;

    @Schema(description = "Montant payé")
    private BigDecimal amount;

    @Schema(description = "Méthode de paiement")
    private String paymentMethod;

    /** SUCCESS | FAILED | PENDING */
    @Schema(description = "Statut du paiement (SUCCESS, FAILED, PENDING)")
    private String status;

    @Schema(description = "Date de création du paiement")
    private LocalDateTime createdAt;

    public PaymentResponse() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getBookingId() { return bookingId; }
    public void setBookingId(Long bookingId) { this.bookingId = bookingId; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
