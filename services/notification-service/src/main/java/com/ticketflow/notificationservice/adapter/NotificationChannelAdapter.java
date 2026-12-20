package com.ticketflow.notificationservice.adapter;

import com.ticketflow.notificationservice.entity.NotificationRecord;
import com.ticketflow.notificationservice.enums.NotificationChannel;

/**
 * Adapter contract for outbound notification channels (CONSOLE, EMAIL, TELEGRAM, ...).
 */
public interface NotificationChannelAdapter {

    NotificationChannel channel();

    void send(NotificationRecord notification);
}
