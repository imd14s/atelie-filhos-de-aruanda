package com.atelie.ecommerce.application.service.subscription;

import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.application.service.shipping.J3FlexCepService;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.subscription.dto.SubscriptionRequest;
import com.atelie.ecommerce.domain.subscription.gateway.SubscriptionGateway;
import com.atelie.ecommerce.domain.subscription.model.Subscription;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.customer.repository.JpaUserAddressRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionItemEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionPlanRepository;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Serviço de aplicação para gestão de assinaturas (CP-1.5).
 * Refatorado para isolar a infraestrutura e retornar Modelos de Domínio.
 */
@Service
@RequiredArgsConstructor
public class UserSubscriptionService {

    private final JpaSubscriptionRepository subscriptionRepository;
    private final JpaSubscriptionPlanRepository planRepository;
    private final JpaUserRepository userRepository;
    private final JpaProductRepository productRepository;
    private final JpaUserAddressRepository addressRepository;
    private final SubscriptionGateway subscriptionGateway;
    private final J3FlexCepService j3FlexCepService;
    private final PaymentService paymentService;
    private final SubscriptionCouponService couponService;

    @Transactional(readOnly = true)
    public List<Subscription> getUserSubscriptions(UUID userId) {
        return subscriptionGateway.findByUserId(userId);
    }

    @Transactional
    public Subscription createSubscription(UUID userId, SubscriptionRequest request) {
        var user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado"));

        var plan = planRepository.findById(request.planId())
                .orElseThrow(() -> new NotFoundException("Plano não encontrado"));

        // Validar frequência
        boolean frequencyValid = plan.getFrequencyRules().stream()
                .anyMatch(r -> r.getFrequency().equals(request.frequency()));
        if (!frequencyValid) {
            throw new IllegalArgumentException("Frequência inválida para este plano");
        }

        // Validar cartão obrigatório
        if (request.cardToken() == null || request.cardToken().isBlank()) {
            throw new BusinessException("Cartão de crédito é obrigatório para criar assinatura");
        }

        // Validar se o cartão é válido (tentar obter customerId e salvar cartão)
        try {
            String customerId = paymentService.getOrCreateCustomerId(userId);
            var savedCard = paymentService.saveCard(customerId, request.cardToken());
            if (savedCard == null) {
                throw new BusinessException("Falha ao validar cartão: não foi possível salvar o cartão");
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("Falha ao validar cartão: " + e.getMessage());
        }

        // Validar CEP com J3Flex
        String cepToValidate = null;
        if (request.shippingAddressId() != null) {
            var address = addressRepository.findById(request.shippingAddressId())
                    .orElseThrow(() -> new NotFoundException("Endereço não encontrado"));
            cepToValidate = address.getZipCode();
        } else if (request.useDynamicAddress() != null && request.useDynamicAddress()) {
            // Buscar endereço principal do usuário
            var mainAddress = addressRepository.findFirstByUserIdOrderByIsDefaultDescCreatedAtDesc(userId);
            if (mainAddress.isPresent()) {
                cepToValidate = mainAddress.get().getZipCode();
            }
        }

        if (cepToValidate != null && !j3FlexCepService.isEligible(cepToValidate)) {
            throw new IllegalArgumentException("CEP não disponível para entrega. Verifique se sua região é atendida.");
        }

        SubscriptionEntity subscription = SubscriptionEntity.builder()
                .user(user)
                .plan(plan)
                .status("ACTIVE")
                .frequency(request.frequency())
                .nextBillingAt(LocalDateTime.now().plusMonths(1))
                .totalPrice(plan.getBasePrice())
                .useDynamicAddress(request.useDynamicAddress() != null ? request.useDynamicAddress() : true)
                .build();

        if (request.shippingAddressId() != null) {
            var address = addressRepository.findById(request.shippingAddressId())
                    .orElseThrow(() -> new NotFoundException("Endereço não encontrado"));
            subscription.setShippingAddress(address);
        }

        if (request.items() != null && !request.items().isEmpty()) {
            List<SubscriptionItemEntity> items = request.items().stream()
                .map(itemReq -> {
                    var product = productRepository.findById(itemReq.productId())
                            .orElseThrow(() -> new NotFoundException("Produto não encontrado"));
                    
                    return SubscriptionItemEntity.builder()
                            .subscription(subscription)
                            .product(product)
                            .quantity(itemReq.quantity())
                            .unitPrice(product.getPrice())
                            .build();
                }).collect(Collectors.toList());
            subscription.setItems(items);
            
            // Recalcular total se houver itens
            BigDecimal itemsTotal = items.stream()
                .map(i -> i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            subscription.setTotalPrice(plan.getBasePrice().add(itemsTotal));
        }

        SubscriptionEntity savedSubscription = subscriptionRepository.save(subscription);
        
        // Gerar cupons automaticamente se o plano for um pacote de cupons
        if (Boolean.TRUE.equals(plan.getIsCouponPack()) || (plan.getCouponBundleCount() != null && plan.getCouponBundleCount() > 0)) {
            couponService.generateCouponsForSubscription(savedSubscription);
        }
        
        return toDomain(savedSubscription);
    }

    @Transactional
    public void cancelSubscription(UUID userId, UUID id) {
        var sub = subscriptionRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Assinatura não encontrada"));

        if (!sub.getUser().getId().equals(userId)) {
            throw new org.springframework.security.access.AccessDeniedException("Não autorizado");
        }

        sub.setStatus("CANCELLED");
        subscriptionRepository.save(sub);
    }

    @Transactional
    public Subscription updateStatus(UUID userId, UUID id, String status, boolean isAdmin) {
        var sub = subscriptionRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Assinatura não encontrada"));

        if (!isAdmin && !sub.getUser().getId().equals(userId)) {
            throw new org.springframework.security.access.AccessDeniedException("Não autorizado");
        }

        sub.setStatus(status);
        return toDomain(subscriptionRepository.save(sub));
    }

    private Subscription toDomain(SubscriptionEntity entity) {
        return Subscription.builder()
                .id(entity.getId())
                .userId(entity.getUser().getId())
                .planId(entity.getPlan().getId())
                .planName(entity.getPlan().getName())
                .status(entity.getStatus())
                .totalPrice(entity.getTotalPrice())
                .frequency(entity.getFrequency())
                .nextBillingAt(entity.getNextBillingAt())
                .createdAt(entity.getCreatedAt())
                .items(entity.getItems() != null ? entity.getItems().stream()
                    .map(item -> Subscription.SubscriptionItem.builder()
                        .productId(item.getProduct().getId())
                        .productName(item.getProduct().getName())
                        .quantity(item.getQuantity())
                        .unitPrice(item.getUnitPrice())
                        .build())
                    .collect(Collectors.toList()) : List.of())
                .build();
    }
}
