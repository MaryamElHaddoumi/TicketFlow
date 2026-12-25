package com.ticketflow.notificationservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI notificationOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("TicketFlow - Notification Service API")
                        .version("1.0.0")
                        .description("Idempotent multi-channel notification service with user preferences and DLT handling")
                        .contact(new Contact().name("TicketFlow Team")));
    }
}
