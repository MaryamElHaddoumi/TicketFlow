package com.ticketflow.ticketservice.controller;

import com.ticketflow.ticketservice.dto.TicketResponse;
import com.ticketflow.ticketservice.dto.TicketVerificationResponse;
import com.ticketflow.ticketservice.service.TicketService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping({"/api/tickets", "/api/v1/tickets"})
@RequiredArgsConstructor
@Tag(name = "Tickets", description = "Ticket issuance, consultation, verification, usage, and cancellation")
public class TicketController {

    private final TicketService ticketService;

    @Operation(summary = "List authenticated user's tickets")
    @GetMapping("/me")
    public List<TicketResponse> getMyTickets(Authentication authentication) {
        Long userId = extractUserId(authentication);
        if (userId == null) {
            throw new AccessDeniedException("User identifier not present in token");
        }
        return ticketService.getByCustomer(userId);
    }

    @Operation(summary = "List all tickets (ADMIN / ORGANIZER)")
    @GetMapping
    public List<TicketResponse> getAll() {
        return ticketService.getAll();
    }

    @Operation(summary = "Get ticket by ID (owner or ADMIN / ORGANIZER)")
    @GetMapping("/{id}")
    public TicketResponse getById(@PathVariable Long id, Authentication authentication) {
        TicketResponse ticket = ticketService.getById(id);
        assertOwnerOrStaff(ticket, authentication);
        return ticket;
    }

    @Operation(summary = "Verify ticket status by code (non-PII response)")
    @GetMapping("/code/{code}/verify")
    public TicketVerificationResponse verifyByCode(@PathVariable String code) {
        return ticketService.verifyByCode(code);
    }

    @Operation(summary = "Get ticket by code (owner or ADMIN / ORGANIZER)")
    @GetMapping("/code/{code}")
    public TicketResponse getByCode(@PathVariable String code, Authentication authentication) {
        TicketResponse ticket = ticketService.getByCode(code);
        assertOwnerOrStaff(ticket, authentication);
        return ticket;
    }

    @Operation(summary = "Get tickets for a customer (owner or ADMIN / ORGANIZER)")
    @GetMapping("/customer/{customerId}")
    public List<TicketResponse> getByCustomer(
            @PathVariable Long customerId,
            Authentication authentication) {
        if (authentication != null && !isStaff(authentication)) {
            Long tokenUserId = extractUserId(authentication);
            if (tokenUserId == null || !tokenUserId.equals(customerId)) {
                throw new AccessDeniedException("You cannot access another customer's tickets");
            }
        }
        return ticketService.getByCustomer(customerId);
    }

    @Operation(summary = "Get tickets for a booking (owner or ADMIN / ORGANIZER)")
    @GetMapping("/booking/{bookingId}")
    public List<TicketResponse> getByBooking(
            @PathVariable Long bookingId,
            Authentication authentication) {
        List<TicketResponse> tickets = ticketService.getByBooking(bookingId);
        if (authentication != null && !isStaff(authentication)) {
            Long tokenUserId = extractUserId(authentication);
            tickets = tickets.stream()
                    .filter(t -> t.customerId() == null || (tokenUserId != null && tokenUserId.equals(t.customerId())))
                    .toList();
        }
        return tickets;
    }

    @Operation(summary = "Mark ticket as used at venue entry (ADMIN / ORGANIZER)")
    @PostMapping("/{id}/use")
    public TicketResponse use(@PathVariable Long id) {
        return ticketService.use(id);
    }

    @Operation(summary = "Cancel a ticket (owner or ADMIN / ORGANIZER)")
    @PostMapping("/{id}/cancel")
    public ResponseEntity<TicketResponse> cancel(@PathVariable Long id, Authentication authentication) {
        if (authentication != null && !isStaff(authentication)) {
            assertOwnerOrStaff(ticketService.getById(id), authentication);
        }
        return ResponseEntity.ok(ticketService.cancel(id));
    }

    private void assertOwnerOrStaff(TicketResponse ticket, Authentication authentication) {
        if (authentication == null || isStaff(authentication)) {
            return;
        }
        Long tokenUserId = extractUserId(authentication);
        if (ticket.customerId() != null && (tokenUserId == null || !tokenUserId.equals(ticket.customerId()))) {
            throw new AccessDeniedException("You cannot access another customer's ticket");
        }
    }

    private boolean isStaff(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(a -> "ROLE_ADMIN".equals(a) || "ROLE_ORGANIZER".equals(a));
    }

    private Long extractUserId(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            return null;
        }
        Object claim = jwt.getClaim("customerId");
        if (claim == null) claim = jwt.getClaim("userId");
        if (claim instanceof Number n) return n.longValue();
        if (claim instanceof String s && !s.isBlank()) {
            try {
                return Long.parseLong(s.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}
