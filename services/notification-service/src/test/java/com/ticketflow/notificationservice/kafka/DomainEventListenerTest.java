package com.ticketflow.notificationservice.kafka;

import com.ticketflow.notificationservice.dto.NotificationRequestDto;
import com.ticketflow.notificationservice.enums.NotificationCategory;
import com.ticketflow.notificationservice.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DomainEventListenerTest {

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private DomainEventListener listener;

    @Test
    void shouldMapTicketIssuedAsTransactional() {
        listener.onDomainEvent(DomainEvent.builder()
                .eventId("t1")
                .eventType("TICKET_ISSUED")
                .bookingId(55L)
                .userId(3L)
                .ticketCode("TF-9988")
                .build());

        ArgumentCaptor<NotificationRequestDto> captor = ArgumentCaptor.forClass(NotificationRequestDto.class);
        verify(notificationService).dispatch(captor.capture());
        assertEquals(NotificationCategory.TRANSACTIONAL, captor.getValue().getCategory());
        assertTrue(captor.getValue().getBody().contains("TF-9988"));
    }

    @Test
    void shouldMapEventPublishedAsInformative() {
        listener.onDomainEvent(DomainEvent.builder()
                .eventId("ev1")
                .eventType("EVENT_PUBLISHED")
                .title("Mawazine 2026")
                .build());

        ArgumentCaptor<NotificationRequestDto> captor = ArgumentCaptor.forClass(NotificationRequestDto.class);
        verify(notificationService).dispatch(captor.capture());
        assertEquals(NotificationCategory.INFORMATIVE, captor.getValue().getCategory());
        assertTrue(captor.getValue().getSubject().contains("Mawazine 2026"));
    }

    @Test
    void shouldIgnoreUnknownEventType() {
        listener.onDomainEvent(DomainEvent.builder()
                .eventId("x1")
                .eventType("UNKNOWN_SOMETHING")
                .build());
        verifyNoInteractions(notificationService);
    }
}
