package com.ticketflow.customerservice.controllers;

import com.ticketflow.customerservice.dto.CustomerProfileUpdateRequest;
import com.ticketflow.customerservice.dto.CustomerRequest;
import com.ticketflow.customerservice.dto.CustomerResponse;
import com.ticketflow.customerservice.entities.Customer;
import com.ticketflow.customerservice.service.CustomerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping({"/api/customers", "/api/v1/customers"})
@Tag(name = "Customers", description = "Customer accounts, profiles, preferences, and account closure")
public class CustomerController {

    private final CustomerService service;

    public CustomerController(CustomerService service) {
        this.service = service;
    }

    @Operation(summary = "Create a customer account (registration / admin)")
    @PostMapping
    ResponseEntity<CustomerResponse> create(@Valid @RequestBody CustomerRequest request) {
        CustomerResponse created = CustomerResponse.from(service.create(request));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Get authenticated customer's profile (auto-provisions from OIDC token if needed)")
    @GetMapping("/me")
    CustomerResponse getMe(Authentication authentication) {
        Jwt jwt = requireJwt(authentication);
        return CustomerResponse.from(service.resolveOrProvisionFromJwt(jwt));
    }

    @Operation(summary = "Update allowed fields on authenticated customer's profile")
    @PutMapping("/me")
    CustomerResponse updateMe(
            @Valid @RequestBody CustomerProfileUpdateRequest request,
            Authentication authentication) {
        Jwt jwt = requireJwt(authentication);
        Customer me = service.resolveOrProvisionFromJwt(jwt);
        return CustomerResponse.from(service.updateProfile(me.getId(), request));
    }

    @Operation(summary = "Close authenticated customer's account (soft close preserving retention rules)")
    @PostMapping("/me/close")
    CustomerResponse closeMe(Authentication authentication) {
        Jwt jwt = requireJwt(authentication);
        Customer me = service.resolveOrProvisionFromJwt(jwt);
        return CustomerResponse.from(service.closeAccount(me.getId()));
    }

    @Operation(summary = "Get a customer by ID (owner or ADMIN)")
    @GetMapping("/{id}")
    CustomerResponse get(@PathVariable Long id, Authentication authentication) {
        assertOwnerOrAdmin(id, authentication);
        return CustomerResponse.from(service.get(id));
    }

    @Operation(summary = "List all customers (ADMIN)")
    @GetMapping
    List<CustomerResponse> list() {
        return service.list().stream().map(CustomerResponse::from).toList();
    }

    @Operation(summary = "Update a customer by ID (owner or ADMIN)")
    @PutMapping("/{id}")
    CustomerResponse update(
            @PathVariable Long id,
            @Valid @RequestBody CustomerRequest request,
            Authentication authentication) {
        assertOwnerOrAdmin(id, authentication);
        return CustomerResponse.from(service.update(id, request));
    }

    @Operation(summary = "Close a customer account by ID (ADMIN)")
    @PostMapping("/{id}/close")
    CustomerResponse close(@PathVariable Long id) {
        return CustomerResponse.from(service.closeAccount(id));
    }

    @Operation(summary = "Delete a customer account by ID (ADMIN)")
    @DeleteMapping("/{id}")
    ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    private Jwt requireJwt(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) {
            return jwt;
        }
        throw new AccessDeniedException("JWT authentication required");
    }

    private void assertOwnerOrAdmin(Long customerId, Authentication authentication) {
        if (authentication == null || isAdmin(authentication)) {
            return;
        }
        if (authentication.getPrincipal() instanceof Jwt jwt) {
            Long tokenCustomerId = extractCustomerId(jwt);
            if (tokenCustomerId != null && tokenCustomerId.equals(customerId)) {
                return;
            }
            Customer target = service.get(customerId);
            if (jwt.getSubject() != null && jwt.getSubject().equals(target.getKeycloakSubject())) {
                return;
            }
            String tokenEmail = jwt.getClaimAsString("email");
            if (tokenEmail != null && tokenEmail.trim().equalsIgnoreCase(target.getEmail())) {
                return;
            }
        }
        throw new AccessDeniedException("You cannot access another customer's account");
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_ADMIN"::equals);
    }

    private Long extractCustomerId(Jwt jwt) {
        Object claim = jwt.getClaim("customerId");
        if (claim == null) {
            claim = jwt.getClaim("userId");
        }
        if (claim instanceof Number n) {
            return n.longValue();
        }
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
