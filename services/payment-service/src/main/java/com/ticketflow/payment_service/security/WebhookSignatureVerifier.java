package com.ticketflow.payment_service.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;

/**
 * Verifies HMAC-SHA256 webhook signatures with anti-replay timestamp validation.
 * Signature format: hex(HMAC-SHA256(secret, timestamp + "." + payload))
 * Optionally prefixed with "sha256=".
 */
@Component
public class WebhookSignatureVerifier {

    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private final String webhookSecret;
    private final long maxSkewSeconds;

    public WebhookSignatureVerifier(
            @Value("${payment.webhook.secret:dev-webhook-secret-change-me}") String webhookSecret,
            @Value("${payment.webhook.max-skew-seconds:300}") long maxSkewSeconds) {
        this.webhookSecret = webhookSecret;
        this.maxSkewSeconds = maxSkewSeconds;
    }

    public boolean verify(String payload, String timestampHeader, String signatureHeader) {
        if (webhookSecret == null || webhookSecret.isBlank()) {
            return false;
        }
        if (payload == null || timestampHeader == null || timestampHeader.isBlank()
                || signatureHeader == null || signatureHeader.isBlank()) {
            return false;
        }

        if (!isTimestampFresh(timestampHeader)) {
            return false;
        }

        String provided = signatureHeader.trim();
        if (provided.startsWith("sha256=")) {
            provided = provided.substring(7);
        }

        String expected = computeSignature(timestampHeader.trim(), payload);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                provided.toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }

    public String computeSignature(String timestamp, String payload) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
            String signedPayload = timestamp + "." + payload;
            byte[] digest = mac.doFinal(signedPayload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to compute webhook HMAC signature", e);
        }
    }

    private boolean isTimestampFresh(String timestampHeader) {
        try {
            long epochSeconds = Long.parseLong(timestampHeader.trim());
            long now = Instant.now().getEpochSecond();
            return Math.abs(now - epochSeconds) <= maxSkewSeconds;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
