package com.ticketflow.customerservice.entities;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "customers", indexes = {
        @Index(name = "idx_customers_email", columnList = "email"),
        @Index(name = "idx_customers_keycloak_subject", columnList = "keycloakSubject"),
        @Index(name = "idx_customers_status", columnList = "status")
})
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String firstName;

    @Column(nullable = false)
    private String lastName;

    @Column(nullable = false, unique = true)
    private String email;

    private String phone;

    @Column(nullable = false, length = 10)
    private String locale = "fr";

    @Column(nullable = false)
    private boolean newsletterOptIn = false;

    @Column(nullable = false)
    private boolean telegramLinked = false;

    @Column(unique = true, length = 255)
    private String keycloakSubject;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CustomerStatus status = CustomerStatus.ACTIVE;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    private Instant closedAt;

    protected Customer() {
        // required by JPA
    }

    public Customer(String firstName, String lastName, String email, String phone) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.status = CustomerStatus.ACTIVE;
        this.locale = "fr";
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public Customer(String firstName, String lastName, String email, String phone,
                    String locale, Boolean newsletterOptIn, String keycloakSubject) {
        this(firstName, lastName, email, phone);
        if (locale != null && !locale.isBlank()) {
            this.locale = locale.trim().toLowerCase();
        }
        if (newsletterOptIn != null) {
            this.newsletterOptIn = newsletterOptIn;
        }
        if (keycloakSubject != null && !keycloakSubject.isBlank()) {
            this.keycloakSubject = keycloakSubject.trim();
        }
    }

    public void update(String firstName, String lastName, String email, String phone) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.updatedAt = Instant.now();
    }

    public void updateProfile(String firstName, String lastName, String phone,
                              String locale, Boolean newsletterOptIn) {
        if (firstName != null && !firstName.isBlank()) {
            this.firstName = firstName.trim();
        }
        if (lastName != null && !lastName.isBlank()) {
            this.lastName = lastName.trim();
        }
        if (phone != null) {
            this.phone = phone.trim();
        }
        if (locale != null && !locale.isBlank()) {
            this.locale = locale.trim().toLowerCase();
        }
        if (newsletterOptIn != null) {
            this.newsletterOptIn = newsletterOptIn;
        }
        this.updatedAt = Instant.now();
    }

    public void close() {
        if (this.status == CustomerStatus.CLOSED) {
            return;
        }
        this.status = CustomerStatus.CLOSED;
        this.newsletterOptIn = false;
        this.telegramLinked = false;
        this.closedAt = Instant.now();
        this.updatedAt = this.closedAt;
    }

    public void linkKeycloakSubject(String subject) {
        if (subject != null && !subject.isBlank()) {
            this.keycloakSubject = subject.trim();
            this.updatedAt = Instant.now();
        }
    }

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
        if (status == null) status = CustomerStatus.ACTIVE;
        if (locale == null || locale.isBlank()) locale = "fr";
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getLocale() { return locale; }
    public boolean isNewsletterOptIn() { return newsletterOptIn; }
    public boolean isTelegramLinked() { return telegramLinked; }
    public String getKeycloakSubject() { return keycloakSubject; }
    public CustomerStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getClosedAt() { return closedAt; }
}
