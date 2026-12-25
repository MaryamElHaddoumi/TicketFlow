package com.ticketflow.notificationservice.kafka;

import com.ticketflow.notificationservice.dto.NotificationRequestDto;
import com.ticketflow.notificationservice.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentEventListenerTest {

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private PaymentEventListener listener;

    @Test
    void shouldIgnoreNullAndEmptyEventTypesSafely() {
        listener.onPaymentEvent(null);
        listener.onPaymentEvent(new PaymentEvent());
        listener.onPaymentEvent(PaymentEvent.builder().eventType("   ").build());
        verifyNoInteractions(notificationService);
    }

    @Test
    void shouldDispatchCancelledPaymentNotification() {
        PaymentEvent event = PaymentEvent.builder()
                .eventId("evt-cancel-1")
                .eventType("PAYMENT_CANCELLED")
                .paymentId(11L)
                .bookingId(99L)
                .userId(7L)
                .amount(new BigDecimal("150.00"))
                .currency("MAD")
                .reason("Expired")
                .correlationId("corr-123")
                .build();

        listener.onPaymentEvent(event);

        ArgumentCaptor<NotificationRequestDto> captor = ArgumentCaptor.forClass(NotificationRequestDto.class);
        verify(notificationService).dispatch(captor.capture());
        NotificationRequestDto req = captor.getValue();
        assertEquals("evt-cancel-1", req.getEventId());
        assertEquals("PAYMENT_CANCELLED", req.getEventType());
        assertEquals(7L, req.getUserId());
        assertEquals("corr-123", req.getCorrelationId());
        assertTrue(req.getSubject().contains("#99"));
        assertTrue(req.getBody().contains("Expired"));
    }

    @Test
    void shouldDispatchSucceededAndRefundedEvents() {
        listener.onPaymentEvent(PaymentEvent.builder()
                .eventId("e1").eventType("PAYMENT_SUCCEEDED")
                .bookingId(1L).amount(BigDecimal.TEN).currency("MAD").transactionReference("TX1").build());
        listener.onPaymentEvent(PaymentEvent.builder()
                .eventId("e2").eventType("PAYMENT_REFUNDED")
                .bookingId(1L).amount(BigDecimal.TEN).currency("MAD").transactionReference("TX1").build());

        verify(notificationService, times(2)).dispatch(any(NotificationRequestDto.class));
    }
}
