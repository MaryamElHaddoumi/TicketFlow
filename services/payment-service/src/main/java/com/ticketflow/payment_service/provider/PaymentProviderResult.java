package com.ticketflow.payment_service.provider;

import com.ticketflow.payment_service.enums.PaymentStatus;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PaymentProviderResult {
    private final PaymentStatus status;
    private final String externalReference;
    private final String message;
}
