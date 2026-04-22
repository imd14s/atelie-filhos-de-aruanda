package com.atelie.ecommerce.api.webhook;

import java.util.Map;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.atelie.ecommerce.application.service.payment.MercadoPagoSecurityService;
import com.atelie.ecommerce.application.service.subscription.SubscriptionRenewalService;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionRepository;

@RestController
@RequestMapping("/api/webhooks/mercado-pago")
@RequiredArgsConstructor
@Slf4j
public class MercadoPagoSubscriptionWebhookController {

	private final JpaSubscriptionRepository subscriptionRepository;
	private final SubscriptionRenewalService renewalService;
	private final MercadoPagoSecurityService securityService;
	private final com.fasterxml.jackson.databind.ObjectMapper objectMapper;

	@PostMapping("/subscription")
	public ResponseEntity<Map<String, String>> handleSubscriptionWebhook(@RequestBody String rawPayload,
			@RequestHeader(value = "x-signature", required = false) String signature,
			@RequestHeader(value = "x-request-id", required = false) String requestId) {

		log.info("[MercadoPagoWebhook] Recebido webhook de assinatura. RequestId={}", requestId);

		try {
			com.fasterxml.jackson.databind.JsonNode root = objectMapper.readTree(rawPayload);
			String topic = root.path("action").asText();
			if (topic.isEmpty())
				topic = root.path("topic").asText();

			String resourceId = root.path("data").path("id").asText();
			if (resourceId.isEmpty())
				resourceId = root.path("id").asText();

			// 1. Validar Segurança (Zero Trust)
			if (!securityService.validateSignature(resourceId, requestId, signature)) {
				log.error("[MercadoPagoWebhook] Assinatura INVÁLIDA para resourceId={}", resourceId);
				return ResponseEntity.status(403).body(Map.of("error", "Invalid signature"));
			}

			log.info("[MercadoPagoWebhook] Processando tipo={}, resourceId={}", topic, resourceId);

			switch (topic) {
				case "subscription.created", "subscription_preapproval.created" -> handleSubscriptionCreated(root);
				case "subscription.updated", "subscription_preapproval.updated" -> handleSubscriptionUpdated(root);
				case "subscription.cancelled" -> handleSubscriptionCancelled(root);
				case "payment" -> handlePayment(root);
				default -> log.warn("[MercadoPagoWebhook] Topic não tratado: {}", topic);
			}
		} catch (Exception exception) {
			log.error("[MercadoPagoWebhook] Erro ao processar webhook: {}", exception.getMessage(), exception);
			return ResponseEntity.ok(Map.of("status", "error_logged"));
		}

		return ResponseEntity.ok(Map.of("status", "received"));
	}

	private void handleSubscriptionCreated(com.fasterxml.jackson.databind.JsonNode payload) {
		final String mpSubscriptionId = getResourceId(payload);
		final String externalReference = payload.path("external_reference").asText();

		if (!externalReference.isEmpty()) {
			try {
				java.util.UUID subscriptionId = java.util.UUID.fromString(externalReference);
				subscriptionRepository.findById(subscriptionId).ifPresent(subscription -> {
					subscription.setMercadoPagoSubscriptionId(mpSubscriptionId);
					subscription.setStatus("ACTIVE");
					subscriptionRepository.save(subscription);
					log.info("[MercadoPagoWebhook] Assinatura {} vinculada ao MP {}", subscriptionId, mpSubscriptionId);
				});
			} catch (IllegalArgumentException exception) {
				log.warn("[MercadoPagoWebhook] External reference inválido: {}", externalReference);
			}
		}
	}

	private void handleSubscriptionUpdated(com.fasterxml.jackson.databind.JsonNode payload) {
		final String mpSubscriptionId = getResourceId(payload);
		final String status = payload.path("status").asText();

		subscriptionRepository.findByMercadoPagoSubscriptionId(mpSubscriptionId).ifPresent(subscription -> {
			subscription.setPaymentStatus(mapMpStatus(status));
			subscriptionRepository.save(subscription);
			log.info("[MercadoPagoWebhook] Assinatura MP {} atualizada para status {}", mpSubscriptionId, status);
		});
	}

	private void handleSubscriptionCancelled(com.fasterxml.jackson.databind.JsonNode payload) {
		final String mpSubscriptionId = getResourceId(payload);

		subscriptionRepository.findByMercadoPagoSubscriptionId(mpSubscriptionId).ifPresent(subscription -> {
			subscription.setStatus("CANCELLED");
			subscription.setCancelledAt(java.time.LocalDateTime.now());
			subscriptionRepository.save(subscription);
			log.info("[MercadoPagoWebhook] Assinatura MP {} cancelada", mpSubscriptionId);
		});
	}

	private void handlePayment(com.fasterxml.jackson.databind.JsonNode payload) {
		final String paymentId = getResourceId(payload);
		final String status = payload.path("status").asText();
		final String mpSubscriptionId = payload.path("subscription_id").asText();

		if (!mpSubscriptionId.isEmpty()) {
			subscriptionRepository.findByMercadoPagoSubscriptionId(mpSubscriptionId).ifPresent(subscription -> {
				subscription.setPaymentStatus(mapMpStatus(status));
				subscriptionRepository.save(subscription);
				log.info("[MercadoPagoWebhook] Pagamento {} para assinatura MP {} - status: {}", paymentId,
						mpSubscriptionId, status);
			});
		}
	}

	private String getResourceId(com.fasterxml.jackson.databind.JsonNode payload) {
String resourceId = payload.path("data").path("id").asText();
    if (resourceId.isEmpty())
      resourceId = payload.path("id").asText();
    return resourceId;
	}

	private String mapMpStatus(String mpStatus) {
		if (mpStatus == null)
			return "PENDING";
		return switch (mpStatus.toLowerCase()) {
			case "approved", "active", "authorized" -> "APPROVED";
			case "pending", "paused", "in_process" -> "PENDING";
			case "cancelled", "deleted", "cancelled_by_payer" -> "CANCELLED";
			case "failed", "rejected" -> "FAILED";
			default -> "PENDING";
		};
	}
}
