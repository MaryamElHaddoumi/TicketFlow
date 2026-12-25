package ticketflow.event_service.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI eventServiceOpenAPI() {

        return new OpenAPI()
                .info(new Info()
                        .title("TicketFlow - Event Service API")
                        .version("1.0.0")
                        .description("""
                            API REST de gestion des événements
                            de la plateforme TicketFlow.

                            ## Fonctionnalités

                            - Création des événements
                            - Consultation du catalogue
                            - Modification des événements
                            - Publication et clôture
                            - Recherche par nom et lieu
                            - Vérification des places disponibles

                            ## Cycle de vie

                            - DRAFT : événement en préparation
                            - PUBLISHED : événement publié
                            - CLOSED : événement clôturé
                            """)
                        .contact(new Contact()
                                .name("Équipe TicketFlow")
                        )
                );
    }
}