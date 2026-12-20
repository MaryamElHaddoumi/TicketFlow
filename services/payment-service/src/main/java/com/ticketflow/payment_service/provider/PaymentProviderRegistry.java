package com.ticketflow.payment_service.provider;

import com.ticketflow.payment_service.exception.InvalidPaymentException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class PaymentProviderRegistry {

    private final Map<String, PaymentProvider> providers;

    public PaymentProviderRegistry(List<PaymentProvider> providerList) {
        this.providers = providerList.stream()
                .collect(Collectors.toMap(
                        p -> p.providerName().toUpperCase(Locale.ROOT),
                        Function.identity()
                ));
    }

    public PaymentProvider getProvider(String name) {
        String key = (name == null || name.isBlank())
                ? SimulatedPaymentProvider.PROVIDER_NAME
                : name.trim().toUpperCase(Locale.ROOT);

        PaymentProvider provider = providers.get(key);
        if (provider == null) {
            throw new InvalidPaymentException("Unsupported payment provider: " + key);
        }
        return provider;
    }
}
