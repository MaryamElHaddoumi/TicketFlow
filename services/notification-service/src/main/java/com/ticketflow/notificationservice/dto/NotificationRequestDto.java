package com.ticketflow.notificationservice.dto;

import com.ticketflow.notificationservice.enums.NotificationCategory;
import com.ticketflow.notificationservice.enums.NotificationChannel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationRequestDto {

    @Size(max = 255)
    private String deduplicationKey;

    @Size(max = 255)
    private String eventId;

    @NotBlank(message = "Event type is required")
    @Size(max = 100)
    private String eventType;

    @Size(max = 255)
    private String aggregateId;

    @Size(max = 100)
    private String correlationId;

    private Long userId;

    @NotBlank(message = "Recipient is required")
    @Size(max = 255)
    private String recipient;

    private NotificationChannel channel;

    private NotificationCategory category;

    @NotBlank(message = "Subject is required")
    @Size(max = 255)
    private String subject;

    @NotBlank(message = "Body is required")
    private String body;
}
