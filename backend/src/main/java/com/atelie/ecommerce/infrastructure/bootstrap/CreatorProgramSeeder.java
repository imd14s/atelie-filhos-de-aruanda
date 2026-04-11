package com.atelie.ecommerce.infrastructure.bootstrap;

import com.atelie.ecommerce.domain.creator.model.CreatorStatus;
import com.atelie.ecommerce.domain.marketing.model.Coupon.CouponType;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.creator.entity.CreatorCommissionEntity;
import com.atelie.ecommerce.infrastructure.persistence.creator.entity.CreatorCouponEntity;
import com.atelie.ecommerce.infrastructure.persistence.creator.entity.CreatorEntity;
import com.atelie.ecommerce.infrastructure.persistence.creator.entity.CreatorSupportMessageEntity;
import com.atelie.ecommerce.infrastructure.persistence.creator.repository.JpaCreatorCommissionRepository;
import com.atelie.ecommerce.infrastructure.persistence.creator.repository.JpaCreatorCouponRepository;
import com.atelie.ecommerce.infrastructure.persistence.creator.repository.JpaCreatorRepository;
import com.atelie.ecommerce.infrastructure.persistence.creator.repository.JpaCreatorSupportMessageRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaCouponRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.CouponEntity;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.OrderEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * Seeder for Creator Program data.
 * Scoped to dev and test profiles only.
 * Ensures at least 10 items in each creator-related table.
 */
@Component
@Profile({"dev", "test"})
@RequiredArgsConstructor
@Slf4j
public class CreatorProgramSeeder implements CommandLineRunner {

    private final JpaUserRepository userRepository;
    private final JpaCreatorRepository creatorRepository;
    private final JpaCouponRepository couponRepository;
    private final JpaCreatorCouponRepository creatorCouponRepository;
    private final JpaOrderRepository orderRepository;
    private final JpaCreatorCommissionRepository commissionRepository;
    private final JpaCreatorSupportMessageRepository supportMessageRepository;

    private final Random random = new Random();

    @Override
    @Transactional
    public void run(String... args) {
        if (creatorRepository.count() >= 10) {
            log.info("ℹ️ CreatorProgramSeeder: Data already seeded (10+ creators). Skipping.");
            return;
        }

        log.info("🚀 CreatorProgramSeeder: Starting data seeding for dev/test...");

        try {
            seedProgram();
            log.info("✅ CreatorProgramSeeder: Seeding completed successfully.");
        } catch (Exception e) {
            log.error("❌ CreatorProgramSeeder: Failed to seed data", e);
        }
    }

    private void seedProgram() {
        // 1. Seed Users and Creators
        List<CreatorEntity> creators = new ArrayList<>();
        for (int i = 1; i <= 12; i++) {
            UserEntity user = createAndSaveUser(i);
            CreatorEntity creator = createAndSaveCreator(user, i);
            creators.add(creator);
        }

        // 2. Seed Coupons and Link to Creators
        for (int i = 0; i < creators.size(); i++) {
            CreatorEntity creator = creators.get(i);
            if (creator.getStatus().equals("APPROVED")) {
                CouponEntity coupon = createAndSaveCoupon(i);
                createAndSaveCreatorCoupon(creator, coupon);
            }
        }

        // 3. Seed Orders and Commissions
        // Using users as customers (buying from creators)
        List<UserEntity> customers = userRepository.findAll();
        for (int i = 0; i < 15; i++) {
            CreatorEntity creator = creators.get(random.nextInt(creators.size()));
            if (!creator.getStatus().equals("APPROVED")) continue;

            UserEntity customer = customers.get(random.nextInt(customers.size()));
            OrderEntity order = createAndSaveOrder(customer, i);
            createAndSaveCommission(creator, order, i);
        }

        // 4. Seed Support Messages
        for (int i = 0; i < 12; i++) {
            CreatorEntity creator = creators.get(random.nextInt(creators.size()));
            createAndSaveSupportMessage(creator, i);
        }
    }

    private UserEntity createAndSaveUser(int index) {
        UserEntity user = UserEntity.builder()
                .id(UUID.randomUUID())
                .name("Creator User " + index)
                .email("creator" + index + "@test.com")
                .password("$2a$10$8.UnVuG9HHgffUDAlk8q7OuV6JTPW7zR68O4tS.Y1c/S6/8gXwL/e") // "password"
                .role("CUSTOMER")
                .active(true)
                .emailVerified(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        return userRepository.save(user);
    }

    private CreatorEntity createAndSaveCreator(UserEntity user, int index) {
        String[] statuses = {"APPROVED", "APPROVED", "APPROVED", "PENDING", "SUSPENDED", "REJECTED"};
        String status = statuses[index % statuses.length];

        CreatorEntity creator = CreatorEntity.builder()
                .id(UUID.randomUUID())
                .userId(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .status(status)
                .code("CREATOR" + index + "CODE")
                .commissionRate(new BigDecimal(random.nextInt(15) + 5)) // 5-20%
                .appliedAt(LocalDateTime.now().minusDays(30))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        if (status.equals("APPROVED")) {
            creator.setApprovedAt(LocalDateTime.now().minusDays(25));
        } else if (status.equals("REJECTED")) {
            creator.setRejectedAt(LocalDateTime.now().minusDays(5));
            creator.setRejectionReason("Perfil incompleto ou inconsistente.");
        } else if (status.equals("SUSPENDED")) {
            creator.setSuspendedAt(LocalDateTime.now().minusDays(2));
            creator.setSuspensionReason("Atividade suspeita detectada.");
        }

        return creatorRepository.save(creator);
    }

    private CouponEntity createAndSaveCoupon(int index) {
        CouponEntity coupon = CouponEntity.builder()
                .code("COUPON_CREATOR_" + index)
                .type(CouponType.PERCENTAGE)
                .value(new BigDecimal("5.00"))
                .usageLimit(100)
                .usageLimitPerUser(1)
                .active(true)
                .isPublic(false)
                .requiresSubscription(false)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        return couponRepository.save(coupon);
    }

    private void createAndSaveCreatorCoupon(CreatorEntity creator, CouponEntity coupon) {
        CreatorCouponEntity creatorCoupon = CreatorCouponEntity.builder()
                .id(UUID.randomUUID())
                .creatorId(creator.getId())
                .couponId(coupon.getId())
                .discountPercentage(coupon.getValue())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        creatorCouponRepository.save(creatorCoupon);
    }

    private OrderEntity createAndSaveOrder(UserEntity customer, int index) {
        ZoneId zone = ZoneId.of("America/Sao_Paulo");
        OrderEntity order = OrderEntity.builder()
                .id(UUID.randomUUID())
                .user(customer)
                .customerName(customer.getName())
                .customerEmail(customer.getEmail())
                .status(OrderStatus.DELIVERED)
                .totalAmount(new BigDecimal(random.nextInt(500) + 100))
                .paymentMethod("CREDIT_CARD")
                .source("SITE")
                .createdAt(OffsetDateTime.now(zone).minusDays(random.nextInt(20) + 1))
                .updatedAt(OffsetDateTime.now(zone))
                .build();
        return orderRepository.save(order);
    }

    private void createAndSaveCommission(CreatorEntity creator, OrderEntity order, int index) {
        String[] statuses = {"PENDING", "AVAILABLE", "PAID", "CANCELLED"};
        String status = statuses[index % statuses.length];

        BigDecimal commissionValue = order.getTotalAmount()
                .multiply(creator.getCommissionRate())
                .divide(new BigDecimal("100"), 2, BigDecimal.ROUND_HALF_UP);

        CreatorCommissionEntity commission = CreatorCommissionEntity.builder()
                .id(UUID.randomUUID())
                .creatorId(creator.getId())
                .orderId(order.getId())
                .value(commissionValue)
                .status(status)
                .createdAt(order.getCreatedAt().toLocalDateTime())
                .updatedAt(LocalDateTime.now())
                .build();

        if (status.equals("AVAILABLE") || status.equals("PAID")) {
            commission.setAvailableAt(LocalDateTime.now().minusDays(5));
        }
        if (status.equals("PAID")) {
            commission.setPaidAt(LocalDateTime.now().minusDays(1));
        }
        if (status.equals("CANCELLED")) {
            commission.setCancelledAt(LocalDateTime.now());
            commission.setCancellationReason("Pedido devolvido pelo cliente.");
        }

        commissionRepository.save(commission);
    }

    private void createAndSaveSupportMessage(CreatorEntity creator, int index) {
        String[] statuses = {"PENDING", "ANSWERED", "CLOSED"};
        String status = statuses[index % statuses.length];

        CreatorSupportMessageEntity message = CreatorSupportMessageEntity.builder()
                .id(UUID.randomUUID())
                .creatorId(creator.getId())
                .message("Dúvida sobre os pagamentos de comissão do mês " + (random.nextInt(12) + 1))
                .status(status)
                .createdAt(LocalDateTime.now().minusDays(random.nextInt(10) + 1))
                .updatedAt(LocalDateTime.now())
                .build();

        if (!status.equals("PENDING")) {
            message.setResponse("Olá! Verificamos que seu pagamento está agendado para o próximo ciclo quinzenal.");
            message.setRespondedAt(LocalDateTime.now().minusHours(random.nextInt(48)));
        }

        supportMessageRepository.save(message);
    }
}
