package com.ticketflow.ticketservice.controller;

import com.ticketflow.ticketservice.dto.TicketResponse;
import com.ticketflow.ticketservice.service.TicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;

    @GetMapping("/{id}")
    public TicketResponse getById(@PathVariable Long id) {
        return ticketService.getById(id);
    }

    @GetMapping("/code/{code}")
    public TicketResponse getByCode(@PathVariable String code) {
        return ticketService.getByCode(code);
    }

    @GetMapping("/customer/{customerId}")
    public List<TicketResponse> getByCustomer(@PathVariable Long customerId) {
        return ticketService.getByCustomer(customerId);
    }

    @GetMapping("/booking/{bookingId}")
    public List<TicketResponse> getByBooking(@PathVariable Long bookingId) {
        return ticketService.getByBooking(bookingId);
    }

    @PostMapping("/{id}/use")
    public TicketResponse use(@PathVariable Long id) {
        return ticketService.use(id);
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<TicketResponse> cancel(@PathVariable Long id) {
        return ResponseEntity.ok(ticketService.cancel(id));
    }
}
