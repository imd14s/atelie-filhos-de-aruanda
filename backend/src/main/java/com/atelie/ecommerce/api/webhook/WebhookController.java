package com.atelie.ecommerce.api.webhook;

import java.math.BigDecimal;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.payment.MercadoPagoSecurityService;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.application.service.webhook.WebhookIdempotencyService;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.payment.model.TransactionResult;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Controller for handling external service webhooks (e.g., Mercado Pago).
 * Follows Clean Architecture by delegating domain logic and persistence to
 * services.
 */
@RestController
@RequestMapping("/api/webhooks")
public class WebhookController {

	private static final Logger log = LoggerFactory.getLogger(WebhookController.class);

	private static final String PROVIDER_MERCADO_PAGO = "MERCADO_PAGO";

	private final OrderService orderService;
	private final PaymentService paymentService;
	private final ObjectMapper objectMapper;
	private final MercadoPagoSecurityService securityService;
	private final WebhookIdempotencyService idempotencyService;

	public WebhookController(OrderService orderService, PaymentService paymentService, ObjectMapper objectMapper,
			MercadoPagoSecurityService securityService, WebhookIdempotencyService idempotencyService) {
		this.orderService = orderService;
		this.paymentService = paymentService;
		this.objectMapper = objectMapper;
		this.securityService = securityService;
		this.idempotencyService = idempotencyService;
	}

    /** Receives and processes Mercado Pago payment notifications. */
    @PostMapping("/mercadopago")
    public ResponseEntity<Void> handleMercadoPago(@RequestBody String rawPayload,
            @RequestHeader(value = "x-signature", required = false) String signatureHeader,
            @RequestHeader(value = "x-request-id", required = false) String requestId) {

        String dataId;
        boolean isLiveMode;

        try {
            isLiveMode = extractLiveMode(rawPayload);
            dataId = extractDataId(rawPayload);
        } catch (IllegalArgumentException exception) {
            log.warn("Invalid payload received in Mercado Pago webhook: {}", exception.getMessage());
            return ResponseEntity.badRequest().build();
        }

		// Validar assinatura (Security First)
		if (!securityService.validateSignature(dataId, requestId, signatureHeader)) {
			log.error("Invalid signature for Mercado Pago webhook. dataId: {}, requestId: {}", dataId, requestId);
			return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
		}

		if (dataId == null) {
			log.warn("Mercado Pago Webhook: dataId not found in payload.");
			return ResponseEntity.ok().build();
		}

		// Idempotency: skip if this provider+dataId was already processed.
		// The (provider, dataId) UNIQUE constraint backs this check in case
		// two concurrent retries arrive at the same time.
		if (idempotencyService.alreadyProcessed(PROVIDER_MERCADO_PAGO, dataId)) {
			log.info("Webhook duplicate skipped: provider={} dataId={} requestId={}", PROVIDER_MERCADO_PAGO, dataId,
					requestId);
			return ResponseEntity.ok().build();
		}

		// Delegar busca e validação para o service de domínio
		TransactionResult payment = paymentService.findByExternalId(dataId, isLiveMode);

		if (payment == null) {
			// MP returned 404 (test ping or stale id) — permanent, no retry needed.
			log.warn("Mercado Pago returned no payment for dataId {}. Acking with 200.", dataId);
			return ResponseEntity.ok().build();
		}

		if (payment.isError()) {
			// Distinguish transient infra failures (timeout / 5xx) from logical errors
			// (4xx malformed responses). Transient → 503 so MP retries automatically;
			// permanent → 200 OK to ack the event (no point in MP retrying).
			String errorMessage = payment.getErrorMessage();
			if (isTransientError(errorMessage)) {
				log.error("Transient error fetching payment {} from Mercado Pago: {}. Returning 503 for retry.", dataId,
						errorMessage);
				return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
			}
			log.error("Non-retryable error fetching payment {} from Mercado Pago: {}.", dataId, errorMessage);
			return ResponseEntity.ok().build();
		}

		String orderIdStr = payment.getExternalReference();
		if (orderIdStr == null || orderIdStr.isBlank()) {
			log.warn("Mercado Pago Webhook: External reference (orderId) missing for payment {}.", dataId);
			return ResponseEntity.ok().build();
		}

		try {
			UUID orderId = UUID.fromString(orderIdStr);
			BigDecimal webhookPaidAmount = payment.getPaidAmount() != null ? payment.getPaidAmount() : payment.getAmount();
			orderService.processPaymentNotification(orderId, webhookPaidAmount, payment.getStatus(), dataId);
		} catch (IllegalArgumentException exception) {
			throw new BusinessException("Invalid order ID format in external reference: " + orderIdStr);
		}

		idempotencyService.markProcessed(PROVIDER_MERCADO_PAGO, dataId, requestId, null, "SUCCESS");
		return ResponseEntity.ok().build();
	}

    /**
     * Heuristic that flags MP infra failures we want Mercado Pago to retry.
     * Conservative: a missing message is treated as permanent (assume controlled
     * 4xx response). Recognized markers: 5xx HTTP codes, "timeout",
     * "connection refused", "Service Unavailable", "Gateway".
     */
    private boolean isTransientError(String errorMessage) {
        if (errorMessage == null || errorMessage.isBlank()) {
            return false;
        }
        String normalized = errorMessage.toLowerCase();
        return normalized.contains("timeout") || normalized.contains("connection refused")
                || normalized.contains("service unavailable") || normalized.contains("gateway")
                || normalized.contains("500") || normalized.contains("502")
                || normalized.contains("503") || normalized.contains("504");
    }

    /**
     * Extracts the data.id from the webhook payload.
     * Attempts JSON parsing first (MP V2 format). If JSON fails or has no data.id,
     * falls back to form-encoded IPN format (id=123&topic=payment).
     * Applies normalization (trim + lowercase) consistent with T01.
     * Rejects dataId containing null bytes or newlines.
     *
     * @param rawPayload the raw request body
     * @return the extracted dataId, or null if not found
     */
    private String extractDataId(String rawPayload) {
        if (rawPayload == null || rawPayload.isBlank()) {
            return null;
        }

        // Try JSON first (MP V2 webhook format)
        try {
            JsonNode root = objectMapper.readTree(rawPayload);
            JsonNode dataNode = root.path("data").path("id");
            if (!dataNode.isMissingNode() && !dataNode.isNull())
                return sanitizeDataId(dataNode.asText());
            JsonNode idNode = root.path("id");
            if (!idNode.isMissingNode() && !idNode.isNull())
                return sanitizeDataId(idNode.asText());
        } catch (JsonProcessingException exception) {
            log.debug("Payload is not valid JSON, attempting form-encoded fallback");
        }

        // Fallback: IPN form-encoded (id=456&topic=payment)
        if (rawPayload.contains("id=")) {
            String dataId = extractFormValue(rawPayload, "id");
            if (dataId != null && !dataId.isBlank()) {
                return sanitizeDataId(dataId);
            }
        }

        return null;
    }

    /**
     * Sanitizes a dataId by applying normalization (trim + lowercase)
     * and rejecting values that contain null bytes or newlines.
     *
     * @param dataId the raw dataId value
     * @return the normalized dataId, or null if it contains invalid characters
     */
    private String sanitizeDataId(String dataId) {
        if (dataId.indexOf('\0') >= 0 || dataId.indexOf('\n') >= 0) {
            log.warn("[SECURITY] dataId contains invalid characters (null byte or newline). Rejected.");
            return null;
        }
        return dataId.trim().toLowerCase();
    }

	/**
	 * Extracts a value from a form-encoded payload by key name.
	 * Parses key=value pairs separated by & to find the specified key.
	 *
	 * @param rawPayload the form-encoded string
	 * @param key        the parameter key to find
	 * @return the decoded value, or null if key not found
	 */
	private String extractFormValue(String rawPayload, String paramKey) {
		String[] pairs = rawPayload.split("&");
		for (String pair : pairs) {
			int equalIndex = pair.indexOf('=');
			if (equalIndex > 0) {
				String currentKey = pair.substring(0, equalIndex).trim();
				if (currentKey.equals(paramKey)) {
					String value = pair.substring(equalIndex + 1);
					return java.net.URLDecoder.decode(value, java.nio.charset.StandardCharsets.UTF_8);
				}
			}
		}
		return null;
	}

	/**
	 * Extracts the live_mode flag from the webhook payload.
	 * Attempts JSON first. If JSON fails, falls back to form-encoded
	 * (defaults to true for IPN as MP IPN does not include live_mode).
	 *
	 * @param rawPayload the raw request body
	 * @return true if live mode, false otherwise
	 */
	private boolean extractLiveMode(String rawPayload) {
		if (rawPayload == null || rawPayload.isBlank()) {
			return true;
		}

		// Try JSON first
		try {
			JsonNode root = objectMapper.readTree(rawPayload);
			return root.path("live_mode").asBoolean(true);
		} catch (JsonProcessingException exception) {
			// Form-encoded IPN does not include live_mode; default to true
			return true;
		}
	}
}
