package com.ticketflow.ticketservice.service;

import com.ticketflow.ticketservice.dto.TicketResponse;
import com.ticketflow.ticketservice.dto.TicketVerificationResponse;
import com.ticketflow.ticketservice.entity.Ticket;
import com.ticketflow.ticketservice.entity.TicketStatus;
import com.ticketflow.ticketservice.kafka.TicketEvent;
import com.ticketflow.ticketservice.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class TicketService {

    private static final String EVENT_SCHEMA_VERSION = "1.0";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final TicketRepository repo;
    private final ApplicationEventPublisher eventPublisher;

    /** Backward-compatible ticket issuance (idempotent by paymentId). */
    public TicketResponse issue(Long bookingId, Long paymentId, Long customerId, Long eventId) {
        return issue(bookingId, paymentId, customerId, eventId, null);
    }

    /**
     * Issues a unique, unpredictable, non-PII ticket code for a confirmed payment (FR-011).
     * Idempotent by paymentId.
     */
    public TicketResponse issue(Long bookingId, Long paymentId, Long customerId, Long eventId, String correlationId) {
        Optional<Ticket> existing = repo.findByPaymentId(paymentId);
        if (existing.isPresent()) {
            log.info("Ticket already issued for paymentId={}", paymentId);
            return TicketResponse.from(existing.get());
        }

        Ticket ticket = Ticket.builder()
                .bookingId(bookingId)
                .paymentId(paymentId)
                .customerId(customerId)
                .eventId(eventId)
                .ticketCode(generateTicketCode())
                .status(TicketStatus.VALID)
                .correlationId(correlationId != null && !correlationId.isBlank()
                        ? correlationId
                        : UUID.randomUUID().toString())
                .build();

        Ticket saved = repo.saveAndFlush(ticket);
        log.info("Ticket issued: id={} code={} bookingId={} paymentId={}",
                saved.getId(), saved.getTicketCode(), bookingId, paymentId);

        publishTicketEvent("TICKET_ISSUED", saved);
        return TicketResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public TicketResponse getById(Long id) {
        return TicketResponse.from(findById(id));
    }

    @Transactional(readOnly = true)
    public List<TicketResponse> getAll() {
        return repo.findAllByOrderByIssuedAtDesc().stream()
                .map(TicketResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public TicketResponse getByCode(String code) {
        return repo.findByTicketCode(code)
                .map(TicketResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Ticket not found: " + code));
    }

    /** Non-PII verification response suitable for access-control checks (FR-011). */
    @Transactional(readOnly = true)
    public TicketVerificationResponse verifyByCode(String code) {
        Ticket ticket = repo.findByTicketCode(code)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Ticket not found: " + code));
        return TicketVerificationResponse.from(ticket);
    }

    @Transactional(readOnly = true)
    public List<TicketResponse> getByCustomer(Long customerId) {
        return repo.findByCustomerIdOrderByIssuedAtDesc(customerId).stream()
                .map(TicketResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TicketResponse> getByBooking(Long bookingId) {
        return repo.findByBookingIdOrderByIssuedAtDesc(bookingId).stream()
                .map(TicketResponse::from)
                .toList();
    }

    /** Marks a valid ticket as used (access control). */
    public TicketResponse use(Long id) {
        Ticket ticket = findById(id);
        if (ticket.getStatus() != TicketStatus.VALID) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ticket is not valid: " + ticket.getStatus());
        }
        ticket.setStatus(TicketStatus.USED);
        ticket.setUsedAt(LocalDateTime.now());
        Ticket saved = repo.saveAndFlush(ticket);
        publishTicketEvent("TICKET_USED", saved);
        return TicketResponse.from(saved);
    }

    /** Cancels a ticket (manual or refund-triggered). */
    public TicketResponse cancel(Long id) {
        Ticket ticket = findById(id);
        if (ticket.getStatus() == TicketStatus.CANCELLED) {
            return TicketResponse.from(ticket);
        }
        if (ticket.getStatus() == TicketStatus.USED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cannot cancel a used ticket");
        }
        ticket.setStatus(TicketStatus.CANCELLED);
        ticket.setCancelledAt(LocalDateTime.now());
        Ticket saved = repo.saveAndFlush(ticket);
        publishTicketEvent("TICKET_CANCELLED", saved);
        return TicketResponse.from(saved);
    }

    /**
     * Cancels ticket(s) automatically when a payment is refunded (FR-012).
     * Safely ignores unknown paymentIds and already-cancelled tickets.
     */
    public Optional<TicketResponse> cancelByPaymentId(Long paymentId) {
        Optional<Ticket> opt = repo.findByPaymentId(paymentId);
        if (opt.isEmpty()) {
            log.info("No ticket found to cancel for refunded paymentId={}", paymentId);
            return Optional.empty();
        }
        Ticket ticket = opt.get();
        if (ticket.getStatus() == TicketStatus.CANCELLED) {
            return Optional.of(TicketResponse.from(ticket));
        }
        if (ticket.getStatus() == TicketStatus.USED) {
            log.warn("Refund received for already-used ticketId={} paymentId={}", ticket.getId(), paymentId);
            return Optional.of(TicketResponse.from(ticket));
        }
        ticket.setStatus(TicketStatus.CANCELLED);
        ticket.setCancelledAt(LocalDateTime.now());
        Ticket saved = repo.saveAndFlush(ticket);
        publishTicketEvent("TICKET_CANCELLED", saved);
        return Optional.of(TicketResponse.from(saved));
    }

    private Ticket findById(Long id) {
        return repo.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found: " + id));
    }

    private String generateTicketCode() {
        byte[] bytes = new byte[18];
        SECURE_RANDOM.nextBytes(bytes);
        return "TF-" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private void publishTicketEvent(String eventType, Ticket ticket) {
        TicketEvent event = TicketEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType(eventType)
                .schemaVersion(EVENT_SCHEMA_VERSION)
                .aggregateId(ticket.getId() != null ? String.valueOf(ticket.getId()) : null)
                .correlationId(ticket.getCorrelationId())
                .ticketId(ticket.getId())
                .bookingId(ticket.getBookingId())
                .paymentId(ticket.getPaymentId())
                .userId(ticket.getCustomerId())
                .eventRefId(ticket.getEventId())
                .ticketCode(ticket.getTicketCode())
                .status(ticket.getStatus().name())
                .timestamp(Instant.now())
                .build();
        eventPublisher.publishEvent(event);
    }
}
