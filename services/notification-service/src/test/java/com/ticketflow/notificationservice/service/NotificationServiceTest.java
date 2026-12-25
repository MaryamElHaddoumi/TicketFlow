package com.ticketflow.notificationservice.service;

import com.ticketflow.notificationservice.adapter.NotificationChannelAdapter;
import com.ticketflow.notificationservice.config.NotificationProperties;
import com.ticketflow.notificationservice.dto.NotificationRequestDto;
import com.ticketflow.notificationservice.dto.NotificationResponseDto;
import com.ticketflow.notificationservice.entity.NotificationPreference;
import com.ticketflow.notificationservice.entity.NotificationRecord;
import com.ticketflow.notificationservice.enums.NotificationCategory;
import com.ticketflow.notificationservice.enums.NotificationChannel;
import com.ticketflow.notificationservice.enums.NotificationStatus;
import com.ticketflow.notificationservice.exception.NotificationNotFoundException;
import com.ticketflow.notificationservice.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private NotificationPreferenceService preferenceService;

    @Mock
    private NotificationChannelAdapter consoleAdapter;

    private NotificationProperties properties;
    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        properties = new NotificationProperties();
        properties.setDefaultChannel(NotificationChannel.CONSOLE);
        properties.setMaxAttempts(2);

        when(consoleAdapter.channel()).thenReturn(NotificationChannel.CONSOLE);

        notificationService = new NotificationService(
                notificationRepository,
                preferenceService,
                properties,
                List.of(consoleAdapter)
        );
    }

    private void mockSave() {
        when(notificationRepository.save(any(NotificationRecord.class)))
                .thenAnswer(inv -> {
                    NotificationRecord r = inv.getArgument(0);
                    if (r.getId() == null) r.setId(1L);
                    return r;
                });
    }

    @Test
    void shouldDispatchNotificationAndMarkSent() {
        mockSave();
        when(notificationRepository.findByDeduplicationKey("evt-1:CONSOLE"))
                .thenReturn(Optional.empty());
        when(preferenceService.findByUserId(10L)).thenReturn(Optional.empty());
        when(preferenceService.resolveRecipient(eq(10L), eq(NotificationChannel.CONSOLE), any(), any()))
                .thenReturn("user-10@ticketflow.local");
        when(preferenceService.isAllowed(any(), eq(NotificationChannel.CONSOLE), eq(NotificationCategory.TRANSACTIONAL)))
                .thenReturn(true);

        NotificationResponseDto res = notificationService.dispatch(NotificationRequestDto.builder()
                .eventId("evt-1")
                .eventType("PAYMENT_SUCCEEDED")
                .userId(10L)
                .subject("Paiement confirmé")
                .body("OK")
                .build());

        assertEquals(NotificationStatus.SENT, res.getStatus());
        assertEquals(1, res.getAttemptCount());
        assertNotNull(res.getSentAt());
        verify(consoleAdapter, times(1)).send(any(NotificationRecord.class));
    }

    @Test
    void shouldDeduplicateAlreadyProcessedEvent() {
        NotificationRecord existing = NotificationRecord.builder()
                .id(7L)
                .deduplicationKey("evt-dup:CONSOLE")
                .eventType("PAYMENT_SUCCEEDED")
                .status(NotificationStatus.SENT)
                .attemptCount(1)
                .build();

        when(notificationRepository.findByDeduplicationKey("evt-dup:CONSOLE"))
                .thenReturn(Optional.of(existing));

        NotificationResponseDto res = notificationService.dispatch(NotificationRequestDto.builder()
                .eventId("evt-dup")
                .eventType("PAYMENT_SUCCEEDED")
                .subject("Paiement confirmé")
                .body("OK")
                .build());

        assertEquals(7L, res.getId());
        assertEquals(NotificationStatus.SENT, res.getStatus());
        verify(consoleAdapter, never()).send(any());
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void shouldSkipInformativeNotificationWhenUnsubscribed() {
        mockSave();
        NotificationPreference pref = NotificationPreference.builder()
                .userId(20L)
                .unsubscribed(true)
                .build();

        when(notificationRepository.findByDeduplicationKey("evt-unsub:CONSOLE"))
                .thenReturn(Optional.empty());
        when(preferenceService.findByUserId(20L)).thenReturn(Optional.of(pref));
        when(preferenceService.resolveRecipient(eq(20L), eq(NotificationChannel.CONSOLE), any(), eq(pref)))
                .thenReturn("user-20@ticketflow.local");
        when(preferenceService.isAllowed(pref, NotificationChannel.CONSOLE, NotificationCategory.INFORMATIVE))
                .thenReturn(false);

        NotificationResponseDto res = notificationService.dispatch(NotificationRequestDto.builder()
                .eventId("evt-unsub")
                .eventType("EVENT_PUBLISHED")
                .category(NotificationCategory.INFORMATIVE)
                .userId(20L)
                .subject("Nouvel événement")
                .body("Détails")
                .build());

        assertEquals(NotificationStatus.SKIPPED_PREFERENCE, res.getStatus());
        verify(consoleAdapter, never()).send(any());
    }

    @Test
    void shouldMoveToDeadLetterAfterMaxFailedAttemptsWithoutThrowing() {
        mockSave();
        when(notificationRepository.findByDeduplicationKey("evt-fail:CONSOLE"))
                .thenReturn(Optional.empty());
        when(preferenceService.findByUserId(null)).thenReturn(Optional.empty());
        when(preferenceService.resolveRecipient(any(), any(), any(), any()))
                .thenReturn("dest@ticketflow.local");
        when(preferenceService.isAllowed(any(), any(), any())).thenReturn(true);
        doThrow(new RuntimeException("channel down")).when(consoleAdapter).send(any());

        NotificationResponseDto res = notificationService.dispatch(NotificationRequestDto.builder()
                .eventId("evt-fail")
                .eventType("PAYMENT_FAILED")
                .recipient("dest@ticketflow.local")
                .subject("Echec")
                .body("Test")
                .build());

        assertEquals(NotificationStatus.DEAD_LETTER, res.getStatus());
        assertEquals(2, res.getAttemptCount());
        assertEquals("channel down", res.getLastError());
    }

    @Test
    void shouldThrowWhenNotificationNotFound() {
        when(notificationRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NotificationNotFoundException.class, () -> notificationService.getById(99L));
    }
}
