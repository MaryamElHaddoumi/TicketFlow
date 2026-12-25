package com.ticketflow.ticketservice.repository;

import com.ticketflow.ticketservice.entity.Ticket;
import com.ticketflow.ticketservice.entity.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    List<Ticket> findByCustomerIdOrderByIssuedAtDesc(Long customerId);
    List<Ticket> findByBookingIdOrderByIssuedAtDesc(Long bookingId);
    List<Ticket> findAllByOrderByIssuedAtDesc();
    Optional<Ticket> findByTicketCode(String ticketCode);
    Optional<Ticket> findByPaymentId(Long paymentId);
    List<Ticket> findByStatus(TicketStatus status);
    boolean existsByPaymentId(Long paymentId);
}
