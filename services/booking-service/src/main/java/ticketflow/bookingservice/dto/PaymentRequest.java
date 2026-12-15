package ticketflow.bookingservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

@Schema(description = "Payload envoyé au payment-service pour initier un paiement")
public class PaymentRequest {

    @Schema(description = "Identifiant de la réservation")
    private Long bookingId;

    @Schema(description = "Montant à payer")
    private BigDecimal amount;

    @Schema(description = "Méthode de paiement (CARD, PAYPAL, …)")
    private String paymentMethod;

    public PaymentRequest() {}

    public PaymentRequest(Long bookingId, BigDecimal amount, String paymentMethod) {
        this.bookingId     = bookingId;
        this.amount        = amount;
        this.paymentMethod = paymentMethod;
    }

    public Long getBookingId() { return bookingId; }
    public void setBookingId(Long bookingId) { this.bookingId = bookingId; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
}
