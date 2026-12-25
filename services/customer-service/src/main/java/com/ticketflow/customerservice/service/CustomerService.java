package com.ticketflow.customerservice.service;

import com.ticketflow.customerservice.dto.CustomerProfileUpdateRequest;
import com.ticketflow.customerservice.dto.CustomerRequest;
import com.ticketflow.customerservice.entities.Customer;
import com.ticketflow.customerservice.exceptions.CustomerNotFoundException;
import com.ticketflow.customerservice.exceptions.DuplicateEmailException;
import com.ticketflow.customerservice.repos.CustomerRepo;
import java.util.List;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CustomerService {

    private final CustomerRepo repo;

    public CustomerService(CustomerRepo repo) {
        this.repo = repo;
    }

    public Customer create(CustomerRequest request) {
        String email = normalize(request.email());
        if (repo.existsByEmail(email)) {
            throw new DuplicateEmailException(email);
        }
        return repo.save(new Customer(
                request.firstName().trim(),
                request.lastName().trim(),
                email,
                request.phone(),
                request.locale(),
                request.newsletterOptIn(),
                null));
    }

    @Transactional(readOnly = true)
    public Customer get(Long id) {
        return repo.findById(id).orElseThrow(() -> new CustomerNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<Customer> list() {
        return repo.findAll();
    }

    public Customer update(Long id, CustomerRequest request) {
        Customer customer = get(id);
        String email = normalize(request.email());
        if (!customer.getEmail().equals(email) && repo.existsByEmail(email)) {
            throw new DuplicateEmailException(email);
        }
        customer.update(request.firstName().trim(), request.lastName().trim(), email, request.phone());
        customer.updateProfile(null, null, null, request.locale(), request.newsletterOptIn());
        return customer;
    }

    public Customer updateProfile(Long id, CustomerProfileUpdateRequest request) {
        Customer customer = get(id);
        if (customer.getStatus() == com.ticketflow.customerservice.entities.CustomerStatus.CLOSED) {
            throw new IllegalStateException("Closed customer account cannot be modified");
        }
        customer.updateProfile(
                request.firstName(),
                request.lastName(),
                request.phone(),
                request.locale(),
                request.newsletterOptIn()
        );
        return customer;
    }

    public Customer closeAccount(Long id) {
        Customer customer = get(id);
        customer.close();
        return customer;
    }

    /**
     * Resolves or auto-provisions the business Customer record for an authenticated OIDC user (FR-005).
     */
    public Customer resolveOrProvisionFromJwt(Jwt jwt) {
        String subject = jwt.getSubject();
        if (subject != null && !subject.isBlank()) {
            var bySubject = repo.findByKeycloakSubject(subject);
            if (bySubject.isPresent()) {
                return bySubject.get();
            }
        }

        String rawEmail = jwt.getClaimAsString("email");
        if (rawEmail != null && !rawEmail.isBlank()) {
            String email = normalize(rawEmail);
            var byEmail = repo.findByEmail(email);
            if (byEmail.isPresent()) {
                Customer existing = byEmail.get();
                if (existing.getKeycloakSubject() == null && subject != null) {
                    existing.linkKeycloakSubject(subject);
                }
                return existing;
            }
        }

        Long tokenCustomerId = extractLongClaim(jwt, "customerId");
        if (tokenCustomerId != null) {
            var byId = repo.findById(tokenCustomerId);
            if (byId.isPresent()) {
                Customer existing = byId.get();
                if (existing.getKeycloakSubject() == null && subject != null) {
                    existing.linkKeycloakSubject(subject);
                }
                return existing;
            }
        }

        String email = (rawEmail != null && !rawEmail.isBlank())
                ? normalize(rawEmail)
                : (subject != null ? subject : "unknown") + "@ticketflow.local";
        String firstName = defaultIfBlank(jwt.getClaimAsString("given_name"),
                defaultIfBlank(jwt.getClaimAsString("preferred_username"), "Client"));
        String lastName = defaultIfBlank(jwt.getClaimAsString("family_name"), "TicketFlow");

        return repo.save(new Customer(firstName, lastName, email, null, "fr", false, subject));
    }

    public void delete(Long id) {
        repo.delete(get(id));
    }

    private String normalize(String email) {
        return email.trim().toLowerCase();
    }

    private String defaultIfBlank(String value, String fallback) {
        return (value != null && !value.isBlank()) ? value.trim() : fallback;
    }

    private Long extractLongClaim(Jwt jwt, String name) {
        Object claim = jwt.getClaim(name);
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
