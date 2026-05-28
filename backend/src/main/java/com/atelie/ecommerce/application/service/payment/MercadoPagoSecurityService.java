package com.atelie.ecommerce.application.service.payment;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.atelie.ecommerce.domain.exception.BusinessException;

/**
 * Service dedicated to Mercado Pago security operations, primarily signature
 * validation.
 */
@Service
public class MercadoPagoSecurityService {

    private static final Logger log = LoggerFactory.getLogger(MercadoPagoSecurityService.class);

    @Value("${app.mercadopago.webhook-secret:}")
    private String webhookSecret;

    /**
     * Validates the Mercado Pago X-Signature header.
     * Applies normalization to match MP's manifest generation:
     * dataId → trim() + lowercase(), requestId → trim(), timestamp → trim().
     * Rejects dataId or requestId containing null bytes or newlines.
     *
     * @param dataId
     *            The ID of the resource (from payload or query param)
     * @param requestId
     *            x-request-id header
     * @param signatureHeader
     *            x-signature header (format: ts=...,v1=...)
     * @return true if valid, false otherwise
     */
    public boolean validateSignature(String dataId, String requestId, String signatureHeader) {
        if (signatureHeader == null || requestId == null || dataId == null) {
            log.warn(
                    "[SECURITY] Missing required fields for signature validation. dataId={}, requestId={}, signature={}",
                    dataId, requestId, signatureHeader != null ? "PRESENT" : "MISSING");
            return false;
        }

        if (containsInvalidCharacters(dataId)) {
            log.warn("[SECURITY] dataId contains invalid characters (null byte or newline). dataId={}", dataId);
            return false;
        }
        if (containsInvalidCharacters(requestId)) {
            log.warn("[SECURITY] requestId contains invalid characters (null byte or newline). requestId={}",
                    requestId);
            return false;
        }

        String normalizedDataId = dataId.trim().toLowerCase();
        String normalizedRequestId = requestId.trim();

        try {
            if (webhookSecret == null || webhookSecret.isBlank()) {
                log.error("[SECURITY] Webhook secret NOT configured. Rejecting webhook for security.");
                return false;
            }

            // Parse Signature Header (ts=123,v1=hex)
            String[] signatureParts = signatureHeader.split(",");
            String timestamp = null;
            String hashVersion = null;
            for (String signaturePart : signatureParts) {
                if (signaturePart.startsWith("ts="))
                    timestamp = signaturePart.substring(3);
                else if (signaturePart.startsWith("v1="))
                    hashVersion = signaturePart.substring(3);
            }

            if (timestamp == null || hashVersion == null) {
                log.warn("[SECURITY] Malformed x-signature header: {}", signatureHeader);
                return false;
            }

            String normalizedTimestamp = timestamp.trim();

            // Manifest format: id:[data.id];request-id:[x-request-id];ts:[ts];
            String manifest = "id:" + normalizedDataId + ";request-id:" + normalizedRequestId + ";ts:"
                    + normalizedTimestamp + ";";

            Mac sha256HMAC = Mac.getInstance("HmacSHA256");
            sha256HMAC.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hashBytes = sha256HMAC.doFinal(manifest.getBytes(StandardCharsets.UTF_8));

            StringBuilder hexString = new StringBuilder();
            for (byte hashByte : hashBytes) {
                String hexValue = Integer.toHexString(0xff & hashByte);
                if (hexValue.length() == 1)
                    hexString.append('0');
                hexString.append(hexValue);
            }

            boolean isValid = hexString.toString().equalsIgnoreCase(hashVersion);

            // Anti-Replay Attack: Validate timestamp is not older than 5 minutes
            if (isValid) {
                try {
                    long tsLong = Long.parseLong(normalizedTimestamp);
                    long currentTime = System.currentTimeMillis() / 1000;
                    if (Math.abs(currentTime - tsLong) > 300) {
                        log.warn(
                                "[SECURITY] Replay attack detected or clock out of sync. ts={}, now={}", tsLong,
                                currentTime);
                        return false;
                    }
                } catch (NumberFormatException exception) {
                    log.warn("[SECURITY] Invalid timestamp format in signature: {}", timestamp);
                    return false;
                }
            }

            if (!isValid) {
                log.error("[SECURITY] Signature mismatch! dataId={}, manifest={}", normalizedDataId, manifest);
            }
            return isValid;

        } catch (NoSuchAlgorithmException | InvalidKeyException exception) {
            throw new BusinessException("Security algorithm error during signature validation", exception);
        }
    }

    /**
     * Checks whether the given string contains invalid characters
     * (null byte or newline) that should be rejected for security.
     *
     * @param value the string to check
     * @return true if the string contains null byte or newline
     */
    private boolean containsInvalidCharacters(String value) {
        return value.indexOf('\0') >= 0 || value.indexOf('\n') >= 0;
    }
}
