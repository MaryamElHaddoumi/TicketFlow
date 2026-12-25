package com.ticketflow.payment_service.audit;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Structured audit logger for privileged and security-sensitive payment actions (FR-020).
 * Never logs secrets, tokens, webhook keys, or card data.
 */
@Slf4j
@Component
public class AuditLogger {

    public void log(String actor, String action, String resource, String outcome) {
        String correlationId = MDC.get("correlationId");
        log.info("AUDIT timestamp={} actor={} action={} resource={} outcome={} correlationId={}",
                Instant.now(),
                sanitize(actor),
                sanitize(action),
                sanitize(resource),
                sanitize(outcome),
                correlationId != null ? correlationId : "n/a");
    }

    private String sanitize(String value) {
        if (value == null || value.isBlank()) {
            return "unknown";
        }
        return value.replaceAll("[\\r\\n\\t]", "_");
    }
}
