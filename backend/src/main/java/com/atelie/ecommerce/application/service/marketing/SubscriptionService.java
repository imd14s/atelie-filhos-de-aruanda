package com.atelie.ecommerce.application.service.marketing;


import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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

    public SubscriptionService(JpaMarketingSubscriptionRepository subscriptionRepository,
            CouponService couponService,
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
        List<Subscription> renewals = subscriptionRepository.findByStatusAndNextBillingAtLessThanEqual(
                Subscription.SubscriptionStatus.ACTIVE.name(), currentTime)
                .stream()
                .map(this::toDomain)
                .collect(Collectors.toList());

        for (Subscription renewal : renewals) {
            try {
                processRenewal(renewal);
            } catch (Exception e) {
                log.error("Failed to renew subscription {}: {}", renewal.getId(), e.getMessage());
            }
        }
    }

    private void processRenewal(Subscription sub) {
        // Here we would call the Payment Gateway (Mercado Pago / Stripe)
        log.info("Processing renewal for user {} - Plan: {}", sub.getUserId(), sub.getPlanName());

        // Simulating SUCCESSful payment
        boolean paymentSuccess = true;

        if (paymentSuccess) {
            // 1. Update next billing date
            sub.setNextBillingAt(calculateNextBilling(sub));

            // Must fetch the entity to update it correctly because Subscription POJO doesn't have everything
            SubscriptionEntity entity = subscriptionRepository.findById(sub.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Assinatura não encontrada"));

            entity.setNextBillingAt(sub.getNextBillingAt());
            subscriptionRepository.save(entity);

            // 2. Generate 2 reward coupons
            generateRewardCoupons(sub.getUserId());

            // 3. Queue success email
            queueSubscriptionEmail(sub, "✨ Renovação de Assinatura Confirmada!",
                    "Olá! Seu Kit do Ateliê Filhos de Aruanda foi renovado com sucesso. " +
                            "Como presente, 2 novos cupons de 10% foram adicionados ao seu perfil!");
        } else {
            // Handle failures (retries or notification)
            queueSubscriptionEmail(sub, "⚠️ Problema na Renovação da Assinatura",
                    "Poxa! Não conseguimos processar o pagamento da sua assinatura. Verifique seus dados de pagamento.");
        }
    }

    private void generateRewardCoupons(UUID userId) {
        for (int index = 0; index < 2; index++) {
            String code = "SUB-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            Coupon coupon = Coupon.builder()
                    .code(code)
                    .type(Coupon.CouponType.PERCENTAGE)
                    .value(new BigDecimal("10.00"))
                    .startDate(LocalDateTime.now())
                    .endDate(LocalDateTime.now().plusDays(20))
                    .usageLimit(1)
                    .usageLimitPerUser(1)
                    .minPurchaseValue(new BigDecimal("50.00"))
                    .ownerId(userId)
                    .active(true)
                    .build();
            couponService.create(coupon);
        }
    }

    private void queueSubscriptionEmail(Subscription sub, String subject, String content) {
        // Find user email (mocked for now, usually join with User table)
        // In a real scenario, we'd fetch the email from the UserEntity
        String userEmail = "cliente@teste.com";

        EmailQueue email = EmailQueue.builder()
                .recipient(userEmail)
                .subject(subject)
                .content(content)
                .priority(EmailQueue.EmailPriority.HIGH)
                .status(EmailQueue.EmailStatus.PENDING)
                .type("SUBSCRIPTION_UPDATE")
                .scheduledAt(LocalDateTime.now())
                .build();
        emailQueueService.save(email);
    }

    private LocalDateTime calculateNextBilling(Subscription sub) {
        if (sub.getFrequency() == Subscription.SubscriptionFrequency.WEEKLY) {
            return sub.getNextBillingAt().plusWeeks(1);
        } else {
            return sub.getNextBillingAt().plusMonths(1);
        }
    }

    private Subscription toDomain(SubscriptionEntity entity) {
        if (entity == null)
            return null;
        return Subscription.builder()
                .id(entity.getId())
                .userId(entity.getUser() != null ? entity.getUser().getId() : null)
                .planName(entity.getPlanName())
                .status(Subscription.SubscriptionStatus.valueOf(entity.getStatus()))
                .frequency(Subscription.SubscriptionFrequency.valueOf(entity.getFrequency()))
                .nextBillingAt(entity.getNextBillingAt())
                .createdAt(entity.getCreatedAt())
                .build();
    }
}
