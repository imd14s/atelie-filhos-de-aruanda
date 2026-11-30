package com.atelie.ecommerce.api.webhook;

import java.util.Base64;
import java.util.Map;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.service.webhook.MelhorEnvioWebhookService;
import com.atelie.ecommerce.application.service.webhook.WebhookIdempotencyService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/api/webhooks")
public class MelhorEnvioWebhookController {

    private static final Logger log = LoggerFactory.getLogger(MelhorEnvioWebhookController.class);
    private static final String PROVIDER_MELHOR_ENVIO = "MELHOR_ENVIO";
    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private final MelhorEnvioWebhookService webhookService;
    private final WebhookIdempotencyService idempotencyService;
    private final ObjectMapper objectMapper;
    private final String webhookSecret;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.atelie.ecommerce.application.service.notification.StaffNotificationService staffNotificationService;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.atelie.ecommerce.application.service.notification.AlertDeduplicationService alertDeduplicationService;

    public MelhorEnvioWebhookController(
            MelhorEnvioWebhookService webhookService,
            WebhookIdempotencyService idempotencyService,
            ObjectMapper objectMapper,
            @org.springframework.beans.factory.annotation.Value("${app.melhorenvio.webhook-secret:}") String webhookSecret) {
        this.webhookService = webhookService;
        this.idempotencyService = idempotencyService;
        this.objectMapper = objectMapper;
        this.webhookSecret = webhookSecret;
    }

    @PostMapping("/melhor-envio")
    public ResponseEntity<Map<String, String>> handleMelhorEnvioWebhook(
            @RequestBody String rawBody,
            @RequestHeader(name = "X-ME-Signature", required = false) String signature) {

        if (rawBody == null || rawBody.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Empty body"));
        }

        // Validate HMAC signature
        if (webhookSecret == null || webhookSecret.isBlank()) {
            log.warn("Melhor Envio webhook secret not configured. Skipping signature validation.");
        } else if (signature == null || !validateHmac(rawBody, signature)) {
            log.warn("Invalid X-ME-Signature for Melhor Envio webhook. Body: {}", rawBody);
            sendWebhookInvalidSignatureAlert("MELHOR_ENVIO", null, null);
            return ResponseEntity.status(403).body(Map.of("error", "Invalid signature"));
        }

        // Parse event
        JsonNode root;
        try {
            root = objectMapper.readTree(rawBody);
        } catch (JsonProcessingException parseError) {
            log.error("Failed to parse Melhor Envio webhook payload: {}", parseError.getMessage());
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid JSON"));
        }

        String event = root.has("event") ? root.get("event").asText() : null;
        JsonNode data = root.get("data");

        if (event == null || data == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Missing event or data"));
        }

        String dataId = data.has("id") ? data.get("id").asText() : null;
        if (dataId == null || dataId.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Missing data.id"));
        }

        // Idempotency check
        if (idempotencyService.alreadyProcessed(PROVIDER_MELHOR_ENVIO, dataId)) {
            log.info("Melhor Envio webhook event already processed: event={} dataId={}", event, dataId);
            return ResponseEntity.ok(Map.of("status", "duplicate"));
        }

        // Process event
        try {
            String tracking = data.has("tracking") ? data.get("tracking").asText(null) : null;
            String status = data.has("status") ? data.get("status").asText(null) : null;

            webhookService.processEvent(event, dataId, tracking, status);

            idempotencyService.markProcessed(PROVIDER_MELHOR_ENVIO, dataId, null,
                    sha256Hex(rawBody), "SUCCESS");

            log.info("Melhor Envio webhook processed: event={} dataId={}", event, dataId);
            return ResponseEntity.ok(Map.of("status", "processed"));
        } catch (Exception processError) {
            log.error("Error processing Melhor Envio webhook event={} dataId={}: {}", event, dataId,
                    processError.getMessage());
            idempotencyService.markProcessed(PROVIDER_MELHOR_ENVIO, dataId, null,
                    sha256Hex(rawBody), "ERROR");
            return ResponseEntity.ok(Map.of("status", "error", "message", processError.getMessage()));
        }
    }

    /**
     * Validates HMAC-SHA256 signature per Melhor Envio webhook docs.
     * The X-ME-Signature header contains the base64-encoded HMAC-SHA256
     * of the raw request body, keyed with the app secret.
     */
    private void sendWebhookInvalidSignatureAlert(String provider, String dataId, String clientIp) {
        if (staffNotificationService == null || alertDeduplicationService == null) {
            return;
        }
        String alertKey = "WEBHOOK_INVALID_SIGNATURE:" + provider + ":" + (dataId == null ? "NA" : dataId);
        if (!alertDeduplicationService.shouldSend(alertKey, com.atelie.ecommerce.application.service.notification.AlertDeduplicationService.P1_WINDOW,
                System.currentTimeMillis())) {
            return;
        }
        try {
            java.util.Map<String, Object> context = new java.util.HashMap<>();
            context.put("provider", provider);
            context.put("data_id", dataId == null ? "" : dataId);
            context.put("client_ip", clientIp == null ? "" : clientIp);
            staffNotificationService.notifyStaff(
                    com.atelie.ecommerce.domain.notification.model.StaffNotificationType.WEBHOOK_INVALID_SIGNATURE, context);
        } catch (Exception ignored) {
        }
    }

    private boolean validateHmac(String body, String signature) {
        try {
            Mac hmac = Mac.getInstance(HMAC_ALGORITHM);
            SecretKeySpec keySpec = new SecretKeySpec(webhookSecret.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                    HMAC_ALGORITHM);
            hmac.init(keySpec);
            byte[] computed = hmac.doFinal(body.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            String computedBase64 = Base64.getEncoder().encodeToString(computed);
            return computedBase64.equals(signature.trim());
        } catch (Exception cryptoError) {
            log.error("HMAC validation error: {}", cryptoError.getMessage());
            return false;
        }
    }

    private static String sha256Hex(String input) {
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder(hash.length * 2);
            for (byte byteItem : hash) {
                hexString.append(String.format("%02x", byteItem));
            }
            return hexString.toString();
        } catch (Exception cryptoError) {
            return "";
        }
    }
}
