package com.ticketflow.payment_service.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI paymentOpenAPI() {

        return new OpenAPI()
                .info(new Info()
                        .title("TicketFlow - Payment Service API")
                        .version("1.0.0")
                        .description(
                                "REST API for payment processing, "
                                        + "payment history, idempotency "
                                        + "and refunds."
                        )
                        .contact(new Contact()
                                .name("TicketFlow Team")));
    }
}
