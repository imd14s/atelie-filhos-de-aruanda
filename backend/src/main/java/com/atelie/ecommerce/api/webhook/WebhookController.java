package com.atelie.ecommerce.api.webhook;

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

	private final OrderService orderService;
	private final PaymentService paymentService;
	private final ObjectMapper objectMapper;
	private final MercadoPagoSecurityService securityService;

	public WebhookController(OrderService orderService, PaymentService paymentService, ObjectMapper objectMapper,
			MercadoPagoSecurityService securityService) {
		this.orderService = orderService;
		this.paymentService = paymentService;
		this.objectMapper = objectMapper;
		this.securityService = securityService;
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
		} catch (BusinessException | IllegalArgumentException exception) {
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

		// Delegar busca e validação para o service de domínio
		TransactionResult payment = paymentService.findByExternalId(dataId, isLiveMode);

		if (payment == null || payment.isError()) {
			log.error("Error fetching payment {} from Mercado Pago.", dataId);
			// Retornamos 200 porque o erro é no processamento/integração, não na rota
			return ResponseEntity.ok().build();
		}

		String orderIdStr = payment.getExternalReference();
		if (orderIdStr == null || orderIdStr.isBlank()) {
			log.warn("Mercado Pago Webhook: External reference (orderId) missing for payment {}.", dataId);
			return ResponseEntity.ok().build();
		}

		try {
			UUID orderId = UUID.fromString(orderIdStr);
			orderService.processPaymentNotification(orderId, payment.getAmount(), payment.getStatus(), dataId);
		} catch (IllegalArgumentException exception) {
			throw new BusinessException("Invalid order ID format in external reference: " + orderIdStr);
		}

		return ResponseEntity.ok().build();
	}

	private String extractDataId(String rawPayload) {
		try {
			JsonNode root = objectMapper.readTree(rawPayload);
			JsonNode dataNode = root.path("data").path("id");
			if (!dataNode.isMissingNode() && !dataNode.isNull())
				return dataNode.asText();
			JsonNode idNode = root.path("id");
			if (!idNode.isMissingNode() && !idNode.isNull())
				return idNode.asText();
		} catch (JsonProcessingException exception) {
			throw new BusinessException("Malformed JSON payload in webhook", exception);
		}
		return null;
	}

	private boolean extractLiveMode(String rawPayload) {
		try {
			JsonNode root = objectMapper.readTree(rawPayload);
			return root.path("live_mode").asBoolean(true);
		} catch (JsonProcessingException exception) {
			throw new BusinessException("Malformed JSON payload in webhook (live_mode check)", exception);
		}
	}
}
