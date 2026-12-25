package com.ticketflow.notificationservice.service;

import com.ticketflow.notificationservice.entity.NotificationPreference;
import com.ticketflow.notificationservice.enums.NotificationCategory;
import com.ticketflow.notificationservice.enums.NotificationChannel;
import com.ticketflow.notificationservice.repository.NotificationPreferenceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class NotificationPreferenceServiceTest {

    @Mock
    private NotificationPreferenceRepository repository;

    @InjectMocks
    private NotificationPreferenceService service;

    @Test
    void shouldAllowTransactionalEvenWhenUnsubscribedIfEnabled() {
        NotificationPreference pref = NotificationPreference.builder()
                .userId(1L)
                .emailEnabled(true)
                .transactionalEnabled(true)
                .unsubscribed(true)
                .build();

        assertTrue(service.isAllowed(pref, NotificationChannel.EMAIL, NotificationCategory.TRANSACTIONAL));
        assertFalse(service.isAllowed(pref, NotificationChannel.EMAIL, NotificationCategory.INFORMATIVE));
        assertFalse(service.isAllowed(pref, NotificationChannel.EMAIL, NotificationCategory.MARKETING));
    }

    @Test
    void shouldRespectChannelToggle() {
        NotificationPreference pref = NotificationPreference.builder()
                .userId(2L)
                .emailEnabled(false)
                .telegramEnabled(true)
                .transactionalEnabled(true)
                .build();

        assertFalse(service.isAllowed(pref, NotificationChannel.EMAIL, NotificationCategory.TRANSACTIONAL));
        assertTrue(service.isAllowed(pref, NotificationChannel.TELEGRAM, NotificationCategory.TRANSACTIONAL));
    }

    @Test
    void shouldResolveRecipientFromPreferencesByChannel() {
        NotificationPreference pref = NotificationPreference.builder()
                .userId(3L)
                .email("client@example.com")
                .telegramChatId("998877")
                .build();

        assertEquals("client@example.com",
                service.resolveRecipient(3L, NotificationChannel.EMAIL, null, pref));
        assertEquals("998877",
                service.resolveRecipient(3L, NotificationChannel.TELEGRAM, null, pref));
        assertEquals("override@example.com",
                service.resolveRecipient(3L, NotificationChannel.EMAIL, "override@example.com", pref));
    }
}
