package com.ticketflow.ticketservice.kafka;

import com.ticketflow.ticketservice.service.TicketService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentEventListenerTest {

    @Mock
    TicketService ticketService;

    @InjectMocks
    PaymentEventListener listener;

    @Test
    void shouldIssueTicketOnPaymentSucceeded() {
        PaymentSucceededEvent event = PaymentSucceededEvent.builder()
                .eventId("e1").eventType("PAYMENT_SUCCEEDED")
                .paymentId(11L).bookingId(22L).userId(33L).eventIdRef(44L)
                .correlationId("corr-1").build();

        listener.onPaymentEvent(event);

        verify(ticketService).issue(22L, 11L, 33L, 44L, "corr-1");
    }

    @Test
    void shouldCancelTicketOnPaymentRefunded() {
        PaymentSucceededEvent event = PaymentSucceededEvent.builder()
                .eventId("e2").eventType("PAYMENT_REFUNDED")
                .paymentId(11L).bookingId(22L).build();

        listener.onPaymentEvent(event);

        verify(ticketService).cancelByPaymentId(11L);
    }

    @Test
    void shouldIgnoreNullAndIrrelevantEvents() {
        listener.onPaymentEvent(null);
        listener.onPaymentEvent(PaymentSucceededEvent.builder().eventType("PAYMENT_PENDING").paymentId(1L).build());
        verifyNoInteractions(ticketService);
    }
}
