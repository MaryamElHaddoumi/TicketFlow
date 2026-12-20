package com.ticketflow.notificationservice.kafka;

import com.ticketflow.notificationservice.dto.NotificationRequestDto;
import com.ticketflow.notificationservice.enums.NotificationCategory;
import com.ticketflow.notificationservice.enums.NotificationChannel;
import com.ticketflow.notificationservice.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Consumes Booking, Ticket, Event, and explicit NotificationRequested domain events (Cahier §7.3).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DomainEventListener {

    private final NotificationService notificationService;

    @KafkaListener(
            topics = {
                    "${notification.topics.booking:booking-events}",
                    "${notification.topics.ticket:ticket-events}",
                    "${notification.topics.event:event-events}",
                    "${notification.topics.requests:notification-requests}"
            },
            groupId = "${spring.kafka.consumer.group-id:notification-service}",
            containerFactory = "domainKafkaListenerContainerFactory")
    public void onDomainEvent(DomainEvent event) {
        if (event == null || event.getEventType() == null || event.getEventType().isBlank()) {
            log.warn("Ignoring null/empty domain event payload");
            return;
        }

        String eventType = event.getEventType().trim().toUpperCase(Locale.ROOT);
        log.info("Domain notification trigger: eventType={} eventId={} correlationId={}",
                eventType, event.getEventId(), event.getCorrelationId());

        NotificationCategory category = parseCategory(event.getCategory(), eventType);
        NotificationChannel channel = parseChannel(event.getChannel());

        String bookingRef = event.getBookingId() != null ? String.valueOf(event.getBookingId()) : "n/a";
        String title = event.getTitle() != null && !event.getTitle().isBlank() ? event.getTitle() : "Événement";

        String subject;
        String body;

        switch (eventType) {
            case "BOOKING_CREATED" -> {
                subject = "Réservation créée — #" + bookingRef;
                body = "Votre réservation #" + bookingRef + " est enregistrée et en attente de paiement.";
            }
            case "BOOKING_CONFIRMED" -> {
                subject = "Réservation confirmée — #" + bookingRef;
                body = "Votre réservation #" + bookingRef + " est confirmée. Merci d'avoir choisi TicketFlow.";
            }
            case "BOOKING_EXPIRED" -> {
                subject = "Réservation expirée — #" + bookingRef;
                body = "Votre réservation temporaire #" + bookingRef + " a expiré et les places ont été libérées.";
            }
            case "BOOKING_CANCELLED" -> {
                subject = "Réservation annulée — #" + bookingRef;
                body = "Votre réservation #" + bookingRef + " a été annulée.";
            }
            case "TICKET_ISSUED" -> {
                String code = event.getTicketCode() != null ? event.getTicketCode() : "disponible dans votre espace";
                subject = "Billet émis — Réservation #" + bookingRef;
                body = "Votre billet est prêt. Code de contrôle : " + code + ".";
            }
            case "EVENT_PUBLISHED" -> {
                subject = "Nouvel événement publié : " + title;
                body = "L'événement « " + title + " » est désormais ouvert à la réservation sur TicketFlow.";
            }
            case "EVENT_CLOSED" -> {
                subject = "Événement clôturé : " + title;
                body = "L'événement « " + title + " » est désormais clôturé.";
            }
            case "NOTIFICATION_REQUESTED" -> {
                subject = event.getSubject() != null && !event.getSubject().isBlank()
                        ? event.getSubject()
                        : "Notification TicketFlow";
                body = event.getBody() != null ? event.getBody() : "";
            }
            default -> {
                log.debug("No notification template configured for eventType={}", eventType);
                return;
            }
        }

        notificationService.dispatch(NotificationRequestDto.builder()
                .eventId(event.getEventId())
                .eventType(eventType)
                .aggregateId(event.getAggregateId())
                .correlationId(event.getCorrelationId())
                .userId(event.getUserId())
                .recipient(event.getRecipient())
                .channel(channel)
                .category(category)
                .subject(subject)
                .body(body)
                .build());
    }

    private NotificationCategory parseCategory(String raw, String eventType) {
        if (raw != null && !raw.isBlank()) {
            try {
                return NotificationCategory.valueOf(raw.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                // fallback below
            }
        }
        if (eventType.startsWith("EVENT_")) {
            return NotificationCategory.INFORMATIVE;
        }
        return NotificationCategory.TRANSACTIONAL;
    }

    private NotificationChannel parseChannel(String raw) {
        if (raw == null || raw.isBlank()) {
            return null; // use default channel
        }
        try {
            return NotificationChannel.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
