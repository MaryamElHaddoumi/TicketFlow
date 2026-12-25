package com.ticketflow.customerservice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ticketflow.customerservice.dto.CustomerProfileUpdateRequest;
import com.ticketflow.customerservice.dto.CustomerRequest;
import com.ticketflow.customerservice.entities.Customer;
import com.ticketflow.customerservice.entities.CustomerStatus;
import com.ticketflow.customerservice.exceptions.CustomerNotFoundException;
import com.ticketflow.customerservice.exceptions.DuplicateEmailException;
import com.ticketflow.customerservice.repos.CustomerRepo;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    CustomerRepo repo;

    @InjectMocks
    CustomerService service;

    private final CustomerRequest request =
            new CustomerRequest("John", "Doe", "  John@Example.com ", "+212600000000");

    @Test
    void createNormalizesEmailAndSaves() {
        when(repo.existsByEmail("john@example.com")).thenReturn(false);
        when(repo.save(any(Customer.class))).thenAnswer(inv -> inv.getArgument(0));

        Customer saved = service.create(request);

        assertThat(saved.getEmail()).isEqualTo("john@example.com");
        assertThat(saved.getStatus()).isEqualTo(CustomerStatus.ACTIVE);
        assertThat(saved.getLocale()).isEqualTo("fr");
        verify(repo).save(any(Customer.class));
    }

    @Test
    void createRejectsDuplicateEmail() {
        when(repo.existsByEmail("john@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(DuplicateEmailException.class);
        verify(repo, never()).save(any());
    }

    @Test
    void getThrowsWhenCustomerDoesNotExist() {
        when(repo.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(42L))
                .isInstanceOf(CustomerNotFoundException.class);
    }

    @Test
    void updateProfileUpdatesAllowedFields() {
        Customer existing = new Customer("John", "Doe", "john@example.com", "+212600000000");
        when(repo.findById(1L)).thenReturn(Optional.of(existing));

        Customer updated = service.updateProfile(1L,
                new CustomerProfileUpdateRequest("Jane", null, "+212611111111", "EN", true));

        assertThat(updated.getFirstName()).isEqualTo("Jane");
        assertThat(updated.getLastName()).isEqualTo("Doe");
        assertThat(updated.getPhone()).isEqualTo("+212611111111");
        assertThat(updated.getLocale()).isEqualTo("en");
        assertThat(updated.isNewsletterOptIn()).isTrue();
    }

    @Test
    void closeAccountMarksClosedAndRejectsSubsequentProfileUpdates() {
        Customer existing = new Customer("John", "Doe", "john@example.com", null, "fr", true, "sub-1");
        when(repo.findById(1L)).thenReturn(Optional.of(existing));

        Customer closed = service.closeAccount(1L);
        assertThat(closed.getStatus()).isEqualTo(CustomerStatus.CLOSED);
        assertThat(closed.isNewsletterOptIn()).isFalse();
        assertThat(closed.getClosedAt()).isNotNull();

        assertThatThrownBy(() -> service.updateProfile(1L,
                new CustomerProfileUpdateRequest("X", null, null, null, null)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void resolveOrProvisionFromJwtCreatesCustomerWhenMissing() {
        Jwt jwt = new Jwt("tok", Instant.now(), Instant.now().plusSeconds(300),
                Map.of("alg", "none"),
                Map.of("sub", "kc-sub-99", "email", "NewUser@TicketFlow.ma",
                        "given_name", "Amine", "family_name", "Test"));

        when(repo.findByKeycloakSubject("kc-sub-99")).thenReturn(Optional.empty());
        when(repo.findByEmail("newuser@ticketflow.ma")).thenReturn(Optional.empty());
        when(repo.save(any(Customer.class))).thenAnswer(inv -> inv.getArgument(0));

        Customer resolved = service.resolveOrProvisionFromJwt(jwt);

        assertThat(resolved.getEmail()).isEqualTo("newuser@ticketflow.ma");
        assertThat(resolved.getFirstName()).isEqualTo("Amine");
        assertThat(resolved.getKeycloakSubject()).isEqualTo("kc-sub-99");
        verify(repo).save(any(Customer.class));
    }

    @Test
    void resolveOrProvisionFromJwtLinksExistingCustomerByEmail() {
        Customer existing = new Customer("Demo", "User", "user1@ticketflow.local", null);
        Jwt jwt = new Jwt("tok", Instant.now(), Instant.now().plusSeconds(300),
                Map.of("alg", "none"),
                Map.of("sub", "kc-sub-1", "email", "user1@ticketflow.local"));

        when(repo.findByKeycloakSubject("kc-sub-1")).thenReturn(Optional.empty());
        when(repo.findByEmail("user1@ticketflow.local")).thenReturn(Optional.of(existing));

        Customer resolved = service.resolveOrProvisionFromJwt(jwt);

        assertThat(resolved.getKeycloakSubject()).isEqualTo("kc-sub-1");
        verify(repo, never()).save(any());
    }
}
