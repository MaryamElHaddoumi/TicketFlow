package ticketflow.bookingservice.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import ticketflow.bookingservice.dto.PaymentRequest;
import ticketflow.bookingservice.dto.PaymentResponse;

/**
 * Fallback activé lorsque payment-service est indisponible (circuit ouvert).
 * Renvoie un PaymentResponse avec statut "PENDING" pour que la réservation
 * reste en PENDING_PAYMENT et ne soit pas confirmée prématurément.
 */
@Component
public class PaymentClientFallback implements PaymentClient {

    private static final Logger log = LoggerFactory.getLogger(PaymentClientFallback.class);

    @Override
    public PaymentResponse initiatePayment(PaymentRequest request) {
        log.warn("payment-service indisponible — circuit ouvert pour bookingId={}",
                request.getBookingId());
        PaymentResponse fallback = new PaymentResponse();
        fallback.setBookingId(request.getBookingId());
        fallback.setAmount(request.getAmount());
        fallback.setPaymentMethod(request.getPaymentMethod());
        fallback.setStatus("PENDING");
        return fallback;
    }
}
