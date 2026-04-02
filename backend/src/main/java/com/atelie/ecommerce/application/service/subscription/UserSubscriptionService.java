package com.atelie.ecommerce.application.service.subscription;

import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.api.subscription.dto.SubscriptionRequestDTO;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.customer.repository.JpaUserAddressRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionItemEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionPlanRepository;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class UserSubscriptionService {

        private static final Logger log = LoggerFactory.getLogger(UserSubscriptionService.class);

        private final JpaSubscriptionRepository subscriptionRepository;
        private final JpaSubscriptionPlanRepository planRepository;
        private final JpaUserRepository userRepository;
        private final JpaProductRepository productRepository;
        private final JpaUserAddressRepository addressRepository;

        public UserSubscriptionService(JpaSubscriptionRepository subscriptionRepository,
                        JpaSubscriptionPlanRepository planRepository,
                        JpaUserRepository userRepository,
                        JpaProductRepository productRepository,
                        JpaUserAddressRepository addressRepository) {
                this.subscriptionRepository = subscriptionRepository;
                this.planRepository = planRepository;
                this.userRepository = userRepository;
                this.productRepository = productRepository;
                this.addressRepository = addressRepository;
        }

        public List<SubscriptionEntity> getUserSubscriptions(UUID userId) {
                return subscriptionRepository.findByUserId(userId);
        }

        @Transactional
        public SubscriptionEntity createSubscription(UUID userId, SubscriptionRequestDTO request) {
                var user = userRepository.findById(userId)
                                .orElseThrow(() -> new NotFoundException("Usuário não encontrado"));

                var plan = planRepository.findById(request.planId())
                                .orElseThrow(() -> new NotFoundException("Plano não encontrado"));

                var frequencyRule = plan.getFrequencyRules().stream()
                                .filter(r -> r.getFrequency().equals(request.frequency()))
                                .findFirst()
                                .orElseThrow(() -> new IllegalArgumentException("Freqüência inválida para este plano"));

                var address = request.shippingAddressId() != null
                                ? addressRepository.findById(request.shippingAddressId()).orElse(null)
                                : null;

                SubscriptionEntity subscription = SubscriptionEntity.builder()
                                .user(user)
                                .plan(plan)
                                .frequency(request.frequency())
                                .status("ACTIVE")
                                .totalPrice(plan.getBasePrice()) // Simplificado: usa o preço base do plano
                                .cardToken(request.cardToken())
                                .shippingAddress(address)
                                .nextBillingAt(LocalDateTime.now()
                                                .plusWeeks(request.frequency().equals("WEEKLY") ? 1 : 4)) // Mock
                                                                                                          // logic
                                .build();

                if (request.items() != null && !request.items().isEmpty()) {
                        List<SubscriptionItemEntity> items = request.items().stream()
                                        .map(itemReq -> {
                                                var product = productRepository.findById(itemReq.productId())
                                                                .orElseThrow(
                                                                                () -> new NotFoundException(
                                                                                                "Produto não encontrado: "
                                                                                                                + itemReq.productId()));
                                                return SubscriptionItemEntity.builder()
                                                                .subscription(subscription)
                                                                .product(product)
                                                                .quantity(itemReq.quantity())
                                                                .unitPrice(product.getPrice())
                                                                .build();
                                        })
                                        .collect(Collectors.toList());
                        subscription.setItems(items);
                }

                return subscriptionRepository.save(subscription);
        }

        @Transactional
        public SubscriptionEntity updateStatus(UUID requesterId, UUID id, String status, boolean isAdmin) {
                var subscription = subscriptionRepository.findById(id)
                                .orElseThrow(() -> new NotFoundException("Assinatura não encontrada"));
                
                if (!isAdmin && !subscription.getUser().getId().equals(requesterId)) {
                        throw new org.springframework.security.access.AccessDeniedException("Você não tem permissão para alterar o status desta assinatura");
                }
                
                subscription.setStatus(status);
                return subscriptionRepository.save(subscription);
        }

        public UUID findUserIdByEmail(String email) {
                return userRepository.findByEmail(email)
                                .map(u -> u.getId())
                                .orElseThrow(() -> new NotFoundException("Usuário não encontrado"));
        }
}
