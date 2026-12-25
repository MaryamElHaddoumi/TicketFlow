package com.ticketflow.ticketservice.service;

import com.ticketflow.ticketservice.dto.TicketResponse;
import com.ticketflow.ticketservice.dto.TicketVerificationResponse;
import com.ticketflow.ticketservice.entity.Ticket;
import com.ticketflow.ticketservice.entity.TicketStatus;
import com.ticketflow.ticketservice.kafka.TicketEvent;
import com.ticketflow.ticketservice.repository.TicketRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    TicketRepository repo;

    @Mock
    ApplicationEventPublisher eventPublisher;

    @InjectMocks
    TicketService service;

    @Test
    void shouldIssueTicketWithUnpredictableCodeAndPublishEvent() {
        when(repo.findByPaymentId(10L)).thenReturn(Optional.empty());
        when(repo.saveAndFlush(any(Ticket.class))).thenAnswer(inv -> {
            Ticket t = inv.getArgument(0);
            t.setId(1L);
            return t;
        });

        TicketResponse res = service.issue(100L, 10L, 5L, null, "corr-1");

        assertEquals(1L, res.id());
        assertEquals(100L, res.bookingId());
        assertEquals(10L, res.paymentId());
        assertEquals(5L, res.customerId());
        assertNull(res.eventId());
        assertEquals(TicketStatus.VALID, res.status());
        assertTrue(res.ticketCode().startsWith("TF-"));
        assertTrue(res.ticketCode().length() >= 20);

        ArgumentCaptor<TicketEvent> captor = ArgumentCaptor.forClass(TicketEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        assertEquals("TICKET_ISSUED", captor.getValue().getEventType());
        assertEquals("corr-1", captor.getValue().getCorrelationId());
    }

    @Test
    void shouldBeIdempotentWhenTicketAlreadyIssuedForPayment() {
        Ticket existing = Ticket.builder()
                .id(7L).bookingId(100L).paymentId(10L).customerId(5L)
                .ticketCode("TF-EXISTING").status(TicketStatus.VALID).build();
        when(repo.findByPaymentId(10L)).thenReturn(Optional.of(existing));

        TicketResponse res = service.issue(100L, 10L, 5L, 99L, "corr-2");

        assertEquals(7L, res.id());
        assertEquals("TF-EXISTING", res.ticketCode());
        verify(repo, never()).saveAndFlush(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void shouldVerifyTicketWithoutExposingCustomerId() {
        Ticket ticket = Ticket.builder()
                .id(2L).bookingId(50L).paymentId(20L).customerId(999L).eventId(77L)
                .ticketCode("TF-VERIFY").status(TicketStatus.VALID).build();
        when(repo.findByTicketCode("TF-VERIFY")).thenReturn(Optional.of(ticket));

        TicketVerificationResponse verify = service.verifyByCode("TF-VERIFY");

        assertTrue(verify.valid());
        assertEquals(TicketStatus.VALID, verify.status());
        assertEquals(77L, verify.eventId());
    }

    @Test
    void shouldMarkValidTicketAsUsedAndRejectReuse() {
        Ticket ticket = Ticket.builder()
                .id(3L).bookingId(51L).paymentId(21L).ticketCode("TF-USE")
                .status(TicketStatus.VALID).build();
        when(repo.findById(3L)).thenReturn(Optional.of(ticket));
        when(repo.saveAndFlush(ticket)).thenReturn(ticket);

        TicketResponse used = service.use(3L);
        assertEquals(TicketStatus.USED, used.status());
        assertNotNull(used.usedAt());
        verify(eventPublisher).publishEvent(any(TicketEvent.class));

        assertThrows(ResponseStatusException.class, () -> service.use(3L));
    }

    @Test
    void shouldCancelTicketOnPaymentRefundAndIgnoreUsedTicket() {
        Ticket validTicket = Ticket.builder()
                .id(4L).bookingId(60L).paymentId(30L).customerId(5L)
                .ticketCode("TF-REF").status(TicketStatus.VALID).build();
        when(repo.findByPaymentId(30L)).thenReturn(Optional.of(validTicket));
        when(repo.saveAndFlush(validTicket)).thenReturn(validTicket);

        Optional<TicketResponse> cancelled = service.cancelByPaymentId(30L);
        assertTrue(cancelled.isPresent());
        assertEquals(TicketStatus.CANCELLED, cancelled.get().status());
        assertNotNull(cancelled.get().cancelledAt());
        verify(eventPublisher).publishEvent(any(TicketEvent.class));

        Ticket usedTicket = Ticket.builder()
                .id(5L).bookingId(61L).paymentId(31L).ticketCode("TF-USED")
                .status(TicketStatus.USED).build();
        when(repo.findByPaymentId(31L)).thenReturn(Optional.of(usedTicket));

        Optional<TicketResponse> res = service.cancelByPaymentId(31L);
        assertTrue(res.isPresent());
        assertEquals(TicketStatus.USED, res.get().status());
    }

    @Test
    void shouldRejectManualCancelOfUsedTicket() {
        Ticket used = Ticket.builder().id(6L).status(TicketStatus.USED).build();
        when(repo.findById(6L)).thenReturn(Optional.of(used));
        assertThrows(ResponseStatusException.class, () -> service.cancel(6L));
    }
}
