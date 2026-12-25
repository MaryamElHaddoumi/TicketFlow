package ticketflow.bookingservice.dto;

import java.time.Instant;

/**
 * Réponse renvoyée par le customer-service.
 * Champs alignés sur com.ticketflow.customerservice.dto.CustomerResponse.
 */
public class CustomerResponse {

    private Long id;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private Instant createdAt;

    public CustomerResponse() {}

    // Constructor used by tests (minimal)
    public CustomerResponse(Long id) {
        this.id = id;
    }

    public CustomerResponse(Long id, String firstName, String lastName,
                            String email, String phone, Instant createdAt) {
        this.id        = id;
        this.firstName = firstName;
        this.lastName  = lastName;
        this.email     = email;
        this.phone     = phone;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
