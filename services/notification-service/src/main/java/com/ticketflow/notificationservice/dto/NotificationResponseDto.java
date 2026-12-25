package com.ticketflow.notificationservice.dto;

import com.ticketflow.notificationservice.enums.NotificationCategory;
import com.ticketflow.notificationservice.enums.NotificationChannel;
import com.ticketflow.notificationservice.enums.NotificationStatus;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationResponseDto {

    private Long id;
    private String deduplicationKey;
    private String eventId;
    private String eventType;
    private String aggregateId;
    private String correlationId;
    private Long userId;
    private String recipient;
    private NotificationChannel channel;
    private NotificationCategory category;
    private String subject;
    private String body;
    private NotificationStatus status;
    private int attemptCount;
    private int maxAttempts;
    private String lastError;
    private LocalDateTime sentAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
