package com.ticketflow.payment_service.dto;

import lombok.*;
import java.math.BigDecimal;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingResponse {

    private Long id;
    private Long customerId;
    private Long eventId;
    private Integer quantity;
    private BigDecimal totalAmount;
    private String status;
}
