package com.ticketflow.notificationservice.kafka;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;

/**
 * Generic versioned event envelope for Booking, Ticket, Event, and NotificationRequested topics (§7.3).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DomainEvent {
    private String eventId;
    private String eventType;
    private String schemaVersion;
    private String aggregateId;
    private String correlationId;
    private Long userId;
    private String recipient;
    private String channel;
    private String category;
    private String subject;
    private String body;
    private Long bookingId;
    private Long eventRefId;
    private String ticketCode;
    private String title;
    private Map<String, Object> metadata;
    private Instant timestamp;
}
