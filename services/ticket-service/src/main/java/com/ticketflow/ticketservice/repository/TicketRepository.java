package com.ticketflow.ticketservice.repository;

import com.ticketflow.ticketservice.entity.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    List<Ticket> findByCustomerId(Long customerId);
    List<Ticket> findByBookingId(Long bookingId);
    Optional<Ticket> findByTicketCode(String ticketCode);
    boolean existsByPaymentId(Long paymentId);
}
