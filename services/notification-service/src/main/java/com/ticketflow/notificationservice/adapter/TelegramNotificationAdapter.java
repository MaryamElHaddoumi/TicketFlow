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
 * Telegram Bot API outbound adapter.
 * Activated only when notification.telegram.enabled=true and TELEGRAM_BOT_TOKEN is provided at runtime.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TelegramNotificationAdapter implements NotificationChannelAdapter {

    private final NotificationProperties properties;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.TELEGRAM;
    }

    @Override
    public void send(NotificationRecord notification) {
        NotificationProperties.Telegram tg = properties.getTelegram();
        if (!tg.isEnabled() || tg.getBotToken() == null || tg.getBotToken().isBlank()) {
            log.info("[TELEGRAM-SIMULATED] chatId={} subject={}",
                    notification.getRecipient(), notification.getSubject());
            return;
        }

        String text = notification.getSubject() + "\n\n" + notification.getBody();
        if (text.length() > 4000) {
            text = text.substring(0, 3997) + "...";
        }

        String url = tg.getApiBaseUrl() + "/bot" + tg.getBotToken() + "/sendMessage";
        String json = String.format(
                "{\"chat_id\":\"%s\",\"text\":\"%s\"}",
                escape(notification.getRecipient()),
                escape(text)
        );

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(5))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("Telegram API returned HTTP " + response.statusCode());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Telegram delivery interrupted", e);
        } catch (Exception e) {
            throw new IllegalStateException("Telegram delivery failed: " + e.getMessage(), e);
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
