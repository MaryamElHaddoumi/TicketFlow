package com.ticketflow.notificationservice.config;

import com.ticketflow.notificationservice.enums.NotificationChannel;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "notification")
@Getter
@Setter
public class NotificationProperties {

    private NotificationChannel defaultChannel = NotificationChannel.CONSOLE;
    private int maxAttempts = 3;
    private long retryBackoffMs = 1000L;
    private String dltSuffix = ".DLT";
    private Topics topics = new Topics();
    private Email email = new Email();
    private Telegram telegram = new Telegram();

    @Getter
    @Setter
    public static class Topics {
        private String payment = "payment-events";
        private String booking = "booking-events";
        private String ticket = "ticket-events";
        private String event = "event-events";
        private String requests = "notification-requests";
    }

    @Getter
    @Setter
    public static class Email {
        private boolean enabled = false;
        private String fromAddress = "no-reply@ticketflow.local";
        private String webhookUrl = "";
    }

    @Getter
    @Setter
    public static class Telegram {
        private boolean enabled = false;
        private String botToken = "";
        private String apiBaseUrl = "https://api.telegram.org";
    }
}
