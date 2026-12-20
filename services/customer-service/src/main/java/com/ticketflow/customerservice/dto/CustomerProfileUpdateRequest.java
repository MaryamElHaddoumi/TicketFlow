package com.ticketflow.customerservice.dto;

import jakarta.validation.constraints.Size;

public record CustomerProfileUpdateRequest(
        @Size(max = 100) String firstName,
        @Size(max = 100) String lastName,
        @Size(max = 40) String phone,
        @Size(max = 10) String locale,
        Boolean newsletterOptIn) {
}
