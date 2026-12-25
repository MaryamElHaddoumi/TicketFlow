package com.ticketflow.customerservice.dto;

import com.ticketflow.customerservice.entities.Customer;
import com.ticketflow.customerservice.entities.CustomerStatus;
import java.time.Instant;

public record CustomerResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        String phone,
        String locale,
        boolean newsletterOptIn,
        boolean telegramLinked,
        CustomerStatus status,
        Instant createdAt,
        Instant updatedAt,
        Instant closedAt) {

    public static CustomerResponse from(Customer c) {
        return new CustomerResponse(
                c.getId(),
                c.getFirstName(),
                c.getLastName(),
                c.getEmail(),
                c.getPhone(),
                c.getLocale(),
                c.isNewsletterOptIn(),
                c.isTelegramLinked(),
                c.getStatus(),
                c.getCreatedAt(),
                c.getUpdatedAt(),
                c.getClosedAt()
        );
    }
}
