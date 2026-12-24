package ticketflow.bookingservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import ticketflow.bookingservice.dto.PaymentRequest;
import ticketflow.bookingservice.dto.PaymentResponse;

/**
 * Client Feign vers payment-service.
 *
 * ⚠️ DÉPENDANCE EXTERNE — payment-service n'est pas encore implémenté
 * dans ce projet. Ce client respecte le contrat attendu déduit du schéma
 * SQL (TicketFlow_Payment.sql) :
 *
 *   POST /api/payments   → crée un paiement
 *
 * Le booking-service utilisera ce client uniquement quand payment-service
 * sera disponible dans Eureka. En attendant, le circuit-breaker renvoie
 * un fallback (statut PENDING_PAYMENT conservé).
 *
 * Contrat attendu (à confirmer avec l'équipe payment-service) :
 *   Request  : { bookingId, amount, currency, idempotencyKey, simulationResult }
 *   Response : { id, bookingId, amount, currency, idempotencyKey, simulationResult, status, createdAt }
 *   status   : "SUCCESS" | "FAILED" | "PENDING"
 */
@FeignClient(name = "payment-service", fallback = PaymentClientFallback.class)
public interface PaymentClient {

    @PostMapping("/api/payments")
    PaymentResponse initiatePayment(@RequestBody PaymentRequest request,
            @org.springframework.web.bind.annotation.RequestHeader("Authorization") String authorization);
}
