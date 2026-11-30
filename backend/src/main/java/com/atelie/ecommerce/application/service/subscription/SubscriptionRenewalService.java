package com.atelie.ecommerce.application.service.subscription;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.payment.port.PaymentGatewayPort;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionRepository;

@Service
@RequiredArgsConstructor
@Slf4j
public class SubscriptionRenewalService {

	private final JpaSubscriptionRepository subscriptionRepository;
	private final PaymentGatewayPort paymentGateway;
	private final UserSubscriptionService subscriptionService;

	@Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.StaffNotificationService staffNotificationService;
	@Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.AlertDeduplicationService alertDeduplicationService;

	@Scheduled(cron = "0 0 2 * * ?")
	@Transactional
	public void processRenewals() {
		log.info("[SubscriptionRenewal] Iniciando verificação de renovações...");

		List<SubscriptionEntity> activeSubscriptions = subscriptionRepository.findAll().stream()
				.filter(item -> "ACTIVE".equals(item.getStatus())).filter(item -> item.getNextBillingAt() != null)
				.filter(item -> !item.getNextBillingAt().isAfter(LocalDateTime.now().plusDays(1))).toList();

		log.info("[SubscriptionRenewal] {} assinaturas para processar", activeSubscriptions.size());

		for (SubscriptionEntity subscription : activeSubscriptions) {
			try {
				processRenewal(subscription);
			} catch (Exception exception) {
				log.error("[SubscriptionRenewal] Erro ao renovar assinatura {}: {}", subscription.getId(),
						exception.getMessage());
			}
		}
	}

	private void processRenewal(SubscriptionEntity subscription) {
		String mpSubscriptionId = subscription.getMercadoPagoSubscriptionId();

		if (mpSubscriptionId == null || mpSubscriptionId.isBlank()) {
			log.warn("[SubscriptionRenewal] Assinatura {} não tem ID do Mercado Pago, tentando criar...",
					subscription.getId());
			createNewSubscription(subscription);
			return;
		}

		BigDecimal amount = subscription.getTotalPrice();
		var result = paymentGateway.chargeSubscription(mpSubscriptionId, amount);

		if (result.isError()) {
			handlePaymentFailure(subscription, result.getErrorMessage());
			return;
		}

		updateSubscriptionAfterRenewal(subscription);
		log.info("[SubscriptionRenewal] Assinatura {} renovada com sucesso", subscription.getId());
	}

	private void createNewSubscription(SubscriptionEntity subscription) {
		Map<String, Object> subscriptionData = new HashMap<>();
		subscriptionData.put("customerId", subscription.getUser().getId().toString());
		subscriptionData.put("planId", subscription.getPlan().getId().toString());
		subscriptionData.put("frequency", subscription.getFrequency());
		subscriptionData.put("amount", subscription.getTotalPrice().doubleValue());
		subscriptionData.put("externalReference", subscription.getId().toString());

		if (subscription.getShippingAddress() != null) {
			subscriptionData.put("shippingAddress", Map.of("street", subscription.getShippingAddress().getStreet(),
					"number", subscription.getShippingAddress().getNumber(), "city",
					subscription.getShippingAddress().getCity(), "state", subscription.getShippingAddress().getState(),
					"zipCode", subscription.getShippingAddress().getZipCode()));
		}

		try {
			String mpSubscriptionId = paymentGateway.createSubscription(subscriptionData);
			subscription.setMercadoPagoSubscriptionId(mpSubscriptionId);
			subscriptionRepository.save(subscription);
			log.info("[SubscriptionRenewal] Assinatura {} criada no Mercado Pago: {}", subscription.getId(),
					mpSubscriptionId);
		} catch (Exception exception) {
			log.error("[SubscriptionRenewal] Erro ao criar assinatura no MP: {}", exception.getMessage());
			handlePaymentFailure(subscription, exception.getMessage());
		}
	}

	private void updateSubscriptionAfterRenewal(SubscriptionEntity subscription) {
		subscription.setLastBillingAt(LocalDateTime.now());

		int daysToAdd = switch (subscription.getFrequency()) {
			case "WEEKLY" -> 7;
			case "BIWEEKLY" -> 15;
			case "MONTHLY" -> 30;
			default -> 30;
		};

		subscription.setNextBillingAt(LocalDateTime.now().plusDays(daysToAdd));
		subscription.setPaymentStatus("APPROVED");
		subscriptionRepository.save(subscription);
	}

	private void handlePaymentFailure(SubscriptionEntity subscription, String errorMessage) {
		subscription.setPaymentStatus("FAILED");
		subscriptionRepository.save(subscription);
		log.error("[SubscriptionRenewal] Pagamento falhou para assinatura {}: {}", subscription.getId(), errorMessage);
		sendSubscriptionRenewalFailedAlert(subscription, errorMessage);
	}

	private void sendSubscriptionRenewalFailedAlert(SubscriptionEntity subscription, String reason) {
		if (staffNotificationService == null || alertDeduplicationService == null || subscription == null) {
			return;
		}
		String alertKey = "SUBSCRIPTION_RENEWAL_FAILED:" + subscription.getId();
		if (!alertDeduplicationService.shouldSend(alertKey, com.atelie.ecommerce.application.service.notification.AlertDeduplicationService.P2_WINDOW,
				System.currentTimeMillis())) {
			return;
		}
		try {
			java.util.Map<String, Object> context = new java.util.HashMap<>();
			context.put("subscription_id", subscription.getId() == null ? "" : subscription.getId().toString());
			context.put("customer_name", subscription.getUser() == null ? "" : (subscription.getUser().getName() == null ? "" : subscription.getUser().getName()));
			context.put("reason", reason == null ? "" : reason);
			staffNotificationService.notifyStaff(
					com.atelie.ecommerce.domain.notification.model.StaffNotificationType.SUBSCRIPTION_RENEWAL_FAILED, context);
		} catch (Exception ignored) {
		}
	}

	/** Processa o status do pagamento retornado pelo Mercado Pago. */
	public void processPaymentStatus(SubscriptionEntity subscription, String mpStatus) {
		if (mpStatus == null) {
			return;
		}

		switch (mpStatus.toLowerCase()) {
			case "approved" :
				subscription.setPaymentStatus("APPROVED");
				subscription.setStatus("ACTIVE");
				log.info("[SubscriptionRenewal] Pagamento aprovado para assinatura {}", subscription.getId());
				break;

			case "pending" :
			case "in_process" :
				subscription.setPaymentStatus("PENDING");
				log.info("[SubscriptionRenewal] Pagamento pendente para assinatura {}", subscription.getId());
				break;

			case "authorized" :
				subscription.setPaymentStatus("AUTHORIZED");
				log.info("[SubscriptionRenewal] Pagamento autorizado (aguardando processamento) para assinatura {}",
						subscription.getId());
				break;

			case "paused" :
				subscription.setPaymentStatus("PAUSED");
				subscription.setStatus("PAUSED");
				log.info("[SubscriptionRenewal] Assinatura pausada pelo Mercado Pago: {}", subscription.getId());
				break;

			case "cancelled" :
			case "deleted" :
				subscription.setPaymentStatus("CANCELLED");
				subscription.setStatus("CANCELLED");
				subscription.setCancelledAt(java.time.LocalDateTime.now());
				log.info("[SubscriptionRenewal] Assinatura cancelada pelo Mercado Pago: {}", subscription.getId());
				break;

			case "expired" :
				subscription.setPaymentStatus("EXPIRED");
				subscription.setStatus("EXPIRED");
				log.info("[SubscriptionRenewal] Assinatura expirada: {}", subscription.getId());
				break;

			case "waiting_payment" :
				subscription.setPaymentStatus("WAITING_PAYMENT");
				log.info("[SubscriptionRenewal] Aguardando pagamento para assinatura {}", subscription.getId());
				break;

			case "rejected" :
			case "failed" :
			default :
				subscription.setPaymentStatus("FAILED");
				log.warn("[SubscriptionRenewal] Pagamento rejeitado/falhou para assinatura {}: {}",
						subscription.getId(), mpStatus);
				break;
		}

		subscriptionRepository.save(subscription);
	}

	@Transactional
	public void cancelAtPeriodEnd(UUID subscriptionId) {
		var subscription = subscriptionRepository.findById(subscriptionId)
				.orElseThrow(() -> new IllegalArgumentException("Assinatura não encontrada"));

		subscription.setCancelAtPeriodEnd(true);
		subscriptionRepository.save(subscription);

		log.info("[SubscriptionRenewal] Assinatura {} marcada para cancelamento ao fim do período", subscriptionId);
	}

	@Transactional
	public void processImmediateCancellation(UUID subscriptionId) {
		var subscription = subscriptionRepository.findById(subscriptionId)
				.orElseThrow(() -> new IllegalArgumentException("Assinatura não encontrada"));

		String mpSubscriptionId = subscription.getMercadoPagoSubscriptionId();
		if (mpSubscriptionId != null && !mpSubscriptionId.isBlank()) {
			try {
				paymentGateway.cancelSubscription(mpSubscriptionId);
			} catch (Exception exception) {
				log.error("[SubscriptionRenewal] Erro ao cancelar no MP: {}", exception.getMessage());
			}
		}

		subscription.setStatus("CANCELLED");
		subscription.setCancelledAt(LocalDateTime.now());
		subscriptionRepository.save(subscription);

		log.info("[SubscriptionRenewal] Assinatura {} cancelada imediatamente", subscriptionId);
	}
}
