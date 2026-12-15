package ticketflow.bookingservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import ticketflow.bookingservice.client.CustomerClient;
import ticketflow.bookingservice.client.EventClient;
import ticketflow.bookingservice.client.PaymentClient;

/**
 * Vérifie que le contexte Spring démarre correctement.
 * Les clients Feign sont mockés pour éviter les appels réseau.
 */
@SpringBootTest
@ActiveProfiles("test")
class BookingServiceApplicationTests {

    @MockitoBean EventClient    eventClient;
    @MockitoBean CustomerClient customerClient;
    @MockitoBean PaymentClient  paymentClient;

    @Test
    void contextLoads() {
        // Si le contexte démarre sans erreur, le test passe.
    }
}
