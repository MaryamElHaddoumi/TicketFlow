package com.ticketflow.ticketservice.service;

import com.ticketflow.ticketservice.dto.TicketResponse;
import com.ticketflow.ticketservice.entity.Ticket;
import com.ticketflow.ticketservice.entity.TicketStatus;
import com.ticketflow.ticketservice.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class TicketService {

    private final TicketRepository repo;

    /** Émet un billet pour un paiement réussi (idempotent). */
    public TicketResponse issue(Long bookingId, Long paymentId, Long customerId, Long eventId) {

        // Idempotence — un paiement ne génère qu'un seul billet
        if (repo.existsByPaymentId(paymentId)) {
            log.info("Ticket already issued for paymentId={}", paymentId);
            return repo.findAll().stream()
                    .filter(t -> t.getPaymentId().equals(paymentId))
                    .findFirst()
                    .map(TicketResponse::from)
                    .orElseThrow();
        }

        Ticket ticket = Ticket.builder()
                .bookingId(bookingId)
                .paymentId(paymentId)
                .customerId(customerId)
                .eventId(eventId)
                .ticketCode(UUID.randomUUID().toString())
                .status(TicketStatus.VALID)
                .build();

        Ticket saved = repo.save(ticket);
        log.info("Ticket issued: code={} bookingId={}", saved.getTicketCode(), bookingId);
        return TicketResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public TicketResponse getById(Long id) {
        return TicketResponse.from(findById(id));
    }

    @Transactional(readOnly = true)
    public TicketResponse getByCode(String code) {
        return repo.findByTicketCode(code)
                .map(TicketResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Ticket not found: " + code));
    }

    @Transactional(readOnly = true)
    public List<TicketResponse> getByCustomer(Long customerId) {
        return repo.findByCustomerId(customerId).stream()
                .map(TicketResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<TicketResponse> getByBooking(Long bookingId) {
        return repo.findByBookingId(bookingId).stream()
                .map(TicketResponse::from).toList();
    }

    /** Marque un billet comme utilisé (contrôle d'accès). */
    public TicketResponse use(Long id) {
        Ticket ticket = findById(id);
        if (ticket.getStatus() != TicketStatus.VALID) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ticket is not valid: " + ticket.getStatus());
        }
        ticket.setStatus(TicketStatus.USED);
        return TicketResponse.from(repo.save(ticket));
    }

    /** Annule un billet (suite à un remboursement). */
    public TicketResponse cancel(Long id) {
        Ticket ticket = findById(id);
        if (ticket.getStatus() == TicketStatus.USED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cannot cancel a used ticket");
        }
        ticket.setStatus(TicketStatus.CANCELLED);
        return TicketResponse.from(repo.save(ticket));
    }

    private Ticket findById(Long id) {
        return repo.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found: " + id));
    }
}
