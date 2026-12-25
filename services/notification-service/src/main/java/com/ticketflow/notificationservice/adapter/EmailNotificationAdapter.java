package com.ticketflow.notificationservice.adapter;

import com.ticketflow.notificationservice.config.NotificationProperties;
import com.ticketflow.notificationservice.entity.NotificationRecord;
import com.ticketflow.notificationservice.enums.NotificationChannel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Provider-agnostic HTTP email adapter.
 * When disabled or unconfigured, falls back safely to simulation logging so demo/CI run without secrets.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmailNotificationAdapter implements NotificationChannelAdapter {

    private final NotificationProperties properties;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.EMAIL;
    }

    @Override
    public void send(NotificationRecord notification) {
        NotificationProperties.Email emailConfig = properties.getEmail();
        if (!emailConfig.isEnabled() || emailConfig.getWebhookUrl() == null || emailConfig.getWebhookUrl().isBlank()) {
            log.info("[EMAIL-SIMULATED] from={} to={} subject={}",
                    emailConfig.getFromAddress(), notification.getRecipient(), notification.getSubject());
            return;
        }

        String json = String.format(
                "{\"from\":\"%s\",\"to\":\"%s\",\"subject\":\"%s\",\"body\":\"%s\"}",
                escape(emailConfig.getFromAddress()),
                escape(notification.getRecipient()),
                escape(notification.getSubject()),
                escape(notification.getBody())
        );

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(emailConfig.getWebhookUrl()))
                    .timeout(Duration.ofSeconds(5))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("Email provider returned HTTP " + response.statusCode());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Email delivery interrupted", e);
        } catch (Exception e) {
            throw new IllegalStateException("Email delivery failed: " + e.getMessage(), e);
        }
    }

    private String escape(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }
}
