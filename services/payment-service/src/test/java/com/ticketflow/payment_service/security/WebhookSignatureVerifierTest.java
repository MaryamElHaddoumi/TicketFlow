package com.ticketflow.payment_service.security;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class WebhookSignatureVerifierTest {

    private final WebhookSignatureVerifier verifier = new WebhookSignatureVerifier("super-secret", 300);

    @Test
    void shouldVerifyValidHmacSignatureWithAndWithoutPrefix() {
        String payload = "{\"eventId\":\"evt-1\",\"status\":\"SUCCESS\"}";
        String timestamp = String.valueOf(Instant.now().getEpochSecond());
        String sig = verifier.computeSignature(timestamp, payload);

        assertTrue(verifier.verify(payload, timestamp, sig));
        assertTrue(verifier.verify(payload, timestamp, "sha256=" + sig));
    }

    @Test
    void shouldRejectTamperedPayload() {
        String timestamp = String.valueOf(Instant.now().getEpochSecond());
        String sig = verifier.computeSignature(timestamp, "{\"status\":\"PENDING\"}");

        assertFalse(verifier.verify("{\"status\":\"SUCCESS\"}", timestamp, sig));
    }

    @Test
    void shouldRejectExpiredTimestampAntiReplay() {
        String payload = "{\"eventId\":\"evt-old\"}";
        String oldTimestamp = String.valueOf(Instant.now().getEpochSecond() - 600);
        String sig = verifier.computeSignature(oldTimestamp, payload);

        assertFalse(verifier.verify(payload, oldTimestamp, sig));
    }

    @Test
    void shouldRejectMissingHeaders() {
        assertFalse(verifier.verify("{}", null, "abc"));
        assertFalse(verifier.verify("{}", "123", null));
        assertFalse(verifier.verify(null, "123", "abc"));
    }
}
