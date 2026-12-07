package com.atelie.ecommerce.application.service.marketing;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.service.company.BrandIdentity;
import com.atelie.ecommerce.application.service.company.BrandIdentityService;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import com.atelie.ecommerce.domain.marketing.model.Subscription;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaMarketingSubscriptionRepository;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionEntity;

@Service
public class SubscriptionService {

	private static final Logger log = LoggerFactory.getLogger(SubscriptionService.class);

	private final JpaMarketingSubscriptionRepository subscriptionRepository;
	private final CouponService couponService;
	private final EmailQueueService emailQueueService;
	private BrandIdentityService brandIdentityService;

	@Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.StaffNotificationService staffNotificationService;
	@Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.AlertDeduplicationService alertDeduplicationService;

	public SubscriptionService(JpaMarketingSubscriptionRepository subscriptionRepository, CouponService couponService,
			EmailQueueService emailQueueService) {
		this.subscriptionRepository = subscriptionRepository;
		this.couponService = couponService;
		this.emailQueueService = emailQueueService;
	}

	@Scheduled(cron = "0 0 1 * * ?") // Runs every day at 01:00 AM
	@Transactional
	public void processDailyRenewals() {
		log.info("Starting daily subscription renewal process...");
		LocalDateTime currentTime = LocalDateTime.now();
		List<Subscription> renewals = subscriptionRepository
				.findByStatusAndNextBillingAtLessThanEqual(Subscription.SubscriptionStatus.ACTIVE.name(), currentTime)
				.stream().map(entity -> toDomain(entity)).collect(Collectors.toList());

		for (Subscription renewal : renewals) {
			try {
				processRenewal(renewal);
			} catch (Exception exception) {
				log.error("Failed to renew subscription {}: {}", renewal.getId(), exception.getMessage());
				sendSchedulerFailureAlert("SubscriptionService", exception.getMessage());
			}
		}
	}

	private void processRenewal(Subscription subscription) {
		// Here we would call the Payment Gateway (Mercado Pago / Stripe)
		log.info("Processing renewal for user {} - Plan: {}", subscription.getUserId(), subscription.getPlanName());

		// Simulating SUCCESSful payment
		boolean paymentSuccess = true;

		if (paymentSuccess) {
			// 1. Update next billing date
			subscription.setNextBillingAt(calculateNextBilling(subscription));

			// Must fetch the entity to update it correctly because Subscription POJO
			// doesn't have
			// everything
			SubscriptionEntity entity = subscriptionRepository.findById(subscription.getId())
					.orElseThrow(() -> new IllegalArgumentException("Assinatura não encontrada"));

			entity.setNextBillingAt(subscription.getNextBillingAt());
			subscriptionRepository.save(entity);

			// 2. Generate 2 reward coupons
			generateRewardCoupons(subscription.getUserId());

			// 3. Queue success email
			queueSubscriptionEmail("✨ Renovação de Assinatura Confirmada!",
					"Olá! Seu Kit do " + brand().storeName() + " foi renovado com sucesso. "
							+ "Como presente, 2 novos cupons de 10% foram adicionados ao seu perfil!");
		} else {
			// Handle failures (retries or notification)
			queueSubscriptionEmail("⚠️ Problema na Renovação da Assinatura",
					"Poxa! Não conseguimos processar o pagamento da sua assinatura. Verifique seus dados de pagamento.");
		}
	}

	private void generateRewardCoupons(UUID userId) {
		for (int index = 0; index < 2; index++) {
			String code = "SUB-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
			Coupon coupon = Coupon.builder().code(code).type(Coupon.CouponType.PERCENTAGE)
					.value(new BigDecimal("10.00")).startDate(LocalDateTime.now())
					.endDate(LocalDateTime.now().plusDays(20)).usageLimit(1).usageLimitPerUser(1)
					.minPurchaseValue(new BigDecimal("50.00")).ownerId(userId).active(true).build();
			couponService.create(coupon);
		}
	}

	private void queueSubscriptionEmail(String subject, String content) {
		// Find user email (mocked for now, usually join with User table)
		// In a real scenario, we'd fetch the email from the UserEntity
		String userEmail = "cliente@teste.com";

		EmailQueue email = EmailQueue.builder().recipient(userEmail).subject(subject).content(content)
				.priority(EmailQueue.EmailPriority.HIGH).status(EmailQueue.EmailStatus.PENDING)
				.type("SUBSCRIPTION_UPDATE").scheduledAt(LocalDateTime.now()).build();
		emailQueueService.save(email);
	}

	private LocalDateTime calculateNextBilling(Subscription subscription) {
		if (subscription.getFrequency() == Subscription.MarketingSubscriptionFrequency.WEEKLY) {
			return subscription.getNextBillingAt().plusWeeks(1);
		} else {
			return subscription.getNextBillingAt().plusMonths(1);
		}
	}

	private Subscription toDomain(SubscriptionEntity entity) {
		if (entity == null)
			return null;
		return Subscription.builder().id(entity.getId())
				.userId(entity.getUser() != null ? entity.getUser().getId() : null).planName(entity.getPlanName())
				.status(Subscription.SubscriptionStatus.valueOf(entity.getStatus()))
				.frequency(parseFrequency(entity.getFrequency()))
				.nextBillingAt(entity.getNextBillingAt()).createdAt(entity.getCreatedAt()).build();
	}

	private void sendSchedulerFailureAlert(String jobName, String reason) {
		if (staffNotificationService == null || alertDeduplicationService == null) {
			return;
		}
		String alertKey = "SCHEDULER_FAILURE:" + jobName;
		if (!alertDeduplicationService.shouldSend(alertKey, com.atelie.ecommerce.application.service.notification.AlertDeduplicationService.P2_WINDOW,
				System.currentTimeMillis())) {
			return;
		}
		try {
			java.util.Map<String, Object> context = new java.util.HashMap<>();
			context.put("job_name", jobName);
			context.put("reason", reason == null ? "" : reason);
			staffNotificationService.notifyStaff(
					com.atelie.ecommerce.domain.notification.model.StaffNotificationType.SCHEDULER_FAILURE, context);
		} catch (Exception ignored) {
		}
	}

	private Subscription.MarketingSubscriptionFrequency parseFrequency(String frequency) {
		if (frequency == null)
			return Subscription.MarketingSubscriptionFrequency.MONTHLY;
		try {
			return Subscription.MarketingSubscriptionFrequency.valueOf(frequency);
		} catch (IllegalArgumentException exception) {
			return Subscription.MarketingSubscriptionFrequency.MONTHLY;
		}
	}

	/**
	 * Recebe a identidade da loja (cadastro da empresa). Opcional: sem ela, usa os
	 * valores padrão.
	 *
	 * @param brandIdentityService identidade da loja
	 */
	@Autowired(required = false)
	public void setBrandIdentityService(BrandIdentityService brandIdentityService) {
		this.brandIdentityService = brandIdentityService;
	}

	/**
	 * Identidade atual da loja.
	 *
	 * @return identidade (padrão quando o serviço não está disponível)
	 */
	private BrandIdentity brand() {
		return BrandIdentityService.currentOrDefault(brandIdentityService);
	}
}
