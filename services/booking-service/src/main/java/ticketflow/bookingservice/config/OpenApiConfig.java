package ticketflow.bookingservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI bookingServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Booking Service API")
                        .description("""
                                Microservice de gestion des réservations TicketFlow.

                                **Statuts de réservation :**
                                - `PENDING_PAYMENT` : réservation créée, en attente de paiement (expire après 15 min)
                                - `CONFIRMED` : paiement réussi, réservation confirmée
                                - `PAYMENT_FAILED` : paiement refusé, places libérées
                                - `EXPIRED` : délai de paiement dépassé, places libérées
                                - `CANCELLED` : annulée manuellement par le client
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Équipe TicketFlow")
                                .email("contact@ticketflow.com"))
                        .license(new License().name("MIT")))
                .servers(List.of(
                        new Server().url("http://localhost:8084").description("Local"),
                        new Server().url("http://localhost:8080/booking-service").description("Via API Gateway")
                ));
    }
}
