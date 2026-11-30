package com.atelie.ecommerce.api.webhook;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.payment.MercadoPagoSecurityService;
import com.atelie.ecommerce.application.service.payment.MercadoPagoSecurityService.SignatureValidationResult;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.application.service.webhook.WebhookIdempotencyService;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.payment.model.TransactionResult;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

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

	@Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.StaffNotificationService staffNotificationService;
	@Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.AlertDeduplicationService alertDeduplicationService;

	public WebhookController(OrderService orderService, PaymentService paymentService, ObjectMapper objectMapper,
			MercadoPagoSecurityService securityService, WebhookIdempotencyService idempotencyService) {
		this.orderService = orderService;
		this.paymentService = paymentService;
		this.objectMapper = objectMapper;
		this.securityService = securityService;
		this.idempotencyService = idempotencyService;
	}

	@PostMapping("/mercadopago")
	public ResponseEntity<?> handleMercadoPago(@RequestBody String rawPayload,
			@RequestHeader(value = "x-signature", required = false) String signatureHeader,
			@RequestHeader(value = "x-request-id", required = false) String requestIdHeader,
			HttpServletRequest request) {

		boolean isLiveMode;
		try {
			isLiveMode = extractLiveMode(rawPayload);
		} catch (IllegalArgumentException exception) {
			log.warn("Invalid payload received in Mercado Pago webhook: {}", exception.getMessage());
			return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Invalid payload");
		}

		String dataId = resolveDataId(request, rawPayload);

		SignatureValidationResult validationResult = securityService.validateSignatureWithFallbacks(request, dataId,
				signatureHeader);

		if (!validationResult.isTrusted()) {
			if (signatureHeader != null && !signatureHeader.isBlank() && !validationResult.hmacVerified()) {
				sendWebhookInvalidSignatureAlert("MERCADO_PAGO", dataId, request.getRemoteAddr());
			}
			if (!isLiveMode && (signatureHeader == null || signatureHeader.isBlank())) {
				log.info("[WEBHOOK] Test ping from Mercado Pago (live_mode=false, no signature). Acking with 200.");
				return ResponseEntity.ok().body("test_ping_ack");
			}

			if (validationResult.hmacVerified()) {
				log.error("[WEBHOOK] HMAC verified but not trusted for dataId={}", dataId);
				return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Forbidden");
			}

			if (dataId == null || dataId.isBlank()) {
				log.warn("[WEBHOOK] No dataId and signature invalid — likely test ping or malformed request.");
				return ResponseEntity.ok().build();
			}

			log.warn(
					"[WEBHOOK] HMAC validation failed for dataId={}. Proceeding with zero-trust: "
							+ "payment will be validated via API fetch. requestId={}",
					dataId, validationResult.resolvedRequestId());
		}

		if (dataId == null || dataId.isBlank()) {
			log.warn("[WEBHOOK] dataId not found in payload or query params.");
			return ResponseEntity.ok().build();
		}

		if (idempotencyService.alreadyProcessed(PROVIDER_MERCADO_PAGO, dataId)) {
			log.info("Webhook duplicate skipped: provider={} dataId={}", PROVIDER_MERCADO_PAGO, dataId);
			return ResponseEntity.ok().build();
		}

		TransactionResult payment = paymentService.findByExternalId(dataId, isLiveMode);

		if (payment == null) {
			log.warn("[WEBHOOK] Mercado Pago returned no payment for dataId {}. Acking with 200.", dataId);
			return ResponseEntity.ok().build();
		}

		if (payment.isError()) {
			String errorMessage = payment.getErrorMessage();
			if (isTransientError(errorMessage)) {
				log.error("[WEBHOOK] Transient error fetching payment {} from MP: {}. Returning 503.", dataId,
						errorMessage);
				return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body("Transient error");
			}
			log.error("[WEBHOOK] Non-retryable error fetching payment {} from MP: {}.", dataId, errorMessage);
			return ResponseEntity.ok().build();
		}

		if (!validationResult.hmacVerified()) {
			log.info(
					"[WEBHOOK] Zero-trust path: payment {} fetched successfully from MP API. "
							+ "Gateway confirmation serves as trust anchor. status={}",
					dataId, payment.getStatus());
		}

		String orderIdStr = payment.getExternalReference();
		if (orderIdStr == null || orderIdStr.isBlank()) {
			log.warn("[WEBHOOK] External reference (orderId) missing for payment {}.", dataId);
			return ResponseEntity.ok().build();
		}

		try {
			UUID orderId = UUID.fromString(orderIdStr);
			BigDecimal webhookPaidAmount = payment.getPaidAmount() != null ? payment.getPaidAmount()
					: payment.getAmount();
			orderService.processPaymentNotification(orderId, webhookPaidAmount, payment.getStatus(), dataId);
		} catch (IllegalArgumentException exception) {
			throw new BusinessException("Invalid order ID format in external reference: " + orderIdStr);
		}

		idempotencyService.markProcessed(PROVIDER_MERCADO_PAGO, dataId, validationResult.resolvedRequestId(), null,
				"SUCCESS");
		return ResponseEntity.ok().build();
	}

	String resolveDataId(HttpServletRequest request, String rawPayload) {
		String queryDataId = request.getParameter("data.id");
		if (queryDataId != null && !queryDataId.isBlank()) {
			return sanitizeDataId(queryDataId);
		}

		String queryId = request.getParameter("id");
		if (queryId != null && !queryId.isBlank()) {
			return sanitizeDataId(queryId);
		}

		String queryResource = request.getParameter("resource");
		if (queryResource != null && !queryResource.isBlank()) {
			return sanitizeDataId(queryResource);
		}

		return extractDataIdFromPayload(rawPayload);
	}

	private boolean isTransientError(String errorMessage) {
		if (errorMessage == null || errorMessage.isBlank()) {
			return false;
		}
		String normalized = errorMessage.toLowerCase();
		return normalized.contains("timeout") || normalized.contains("connection refused")
				|| normalized.contains("service unavailable") || normalized.contains("gateway")
				|| normalized.contains("500") || normalized.contains("502") || normalized.contains("503")
				|| normalized.contains("504");
	}

	private String extractDataIdFromPayload(String rawPayload) {
		if (rawPayload == null || rawPayload.isBlank()) {
			return null;
		}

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

		if (rawPayload.contains("id=")) {
			String dataId = extractFormValue(rawPayload, "id");
			if (dataId != null && !dataId.isBlank()) {
				return sanitizeDataId(dataId);
			}
		}

		return null;
	}

	private String sanitizeDataId(String dataId) {
		if (dataId.indexOf('\0') >= 0 || dataId.indexOf('\n') >= 0) {
			log.warn("[SECURITY] dataId contains invalid characters (null byte or newline). Rejected.");
			return null;
		}
		return dataId.trim().toLowerCase();
	}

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

	private boolean extractLiveMode(String rawPayload) {
		if (rawPayload == null || rawPayload.isBlank()) {
			return true;
		}

		try {
			JsonNode root = objectMapper.readTree(rawPayload);
			return root.path("live_mode").asBoolean(true);
		} catch (JsonProcessingException exception) {
			return true;
		}
	}
}
