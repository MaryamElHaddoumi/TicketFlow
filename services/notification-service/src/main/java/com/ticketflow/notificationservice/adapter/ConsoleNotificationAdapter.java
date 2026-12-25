package com.ticketflow.notificationservice.adapter;

import com.ticketflow.notificationservice.entity.NotificationRecord;
import com.ticketflow.notificationservice.enums.NotificationChannel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class ConsoleNotificationAdapter implements NotificationChannelAdapter {

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.CONSOLE;
    }

    @Override
    public void send(NotificationRecord notification) {
        log.info("=== NOTIFICATION [{}] ===", notification.getCategory());
        log.info("Event   : {} (dedup={})", notification.getEventType(), notification.getDeduplicationKey());
        log.info("To      : {}", notification.getRecipient());
        log.info("Subject : {}", notification.getSubject());
        log.info("Body    : {}", notification.getBody());
        log.info("CorrId  : {}", notification.getCorrelationId());
        log.info("==========================");
    }
}
