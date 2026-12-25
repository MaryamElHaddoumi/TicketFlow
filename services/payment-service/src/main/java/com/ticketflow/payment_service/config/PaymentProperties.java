package com.ticketflow.payment_service.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "payment")
@Getter
@Setter
public class PaymentProperties {

    private String defaultProvider = "SIMULATED";

    private Simulation simulation = new Simulation();

    private BookingValidation bookingValidation = new BookingValidation();

    private Kafka kafka = new Kafka();

    private Webhook webhook = new Webhook();

    @Getter
    @Setter
    public static class Simulation {
        /**
         * Enables /simulate endpoints. MUST be false in production (Cahier §7.2).
         */
        private boolean enabled = true;
    }

    @Getter
    @Setter
    public static class BookingValidation {
        private boolean enabled = false;
    }

    @Getter
    @Setter
    public static class Kafka {
        private String topic = "payment-events";
        private boolean enabled = false;
    }

    @Getter
    @Setter
    public static class Webhook {
        private String secret = "dev-webhook-secret-change-me";
        private long maxSkewSeconds = 300;
    }
}
