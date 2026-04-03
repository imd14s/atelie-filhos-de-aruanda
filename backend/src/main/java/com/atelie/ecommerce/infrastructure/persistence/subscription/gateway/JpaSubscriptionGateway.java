package com.atelie.ecommerce.infrastructure.persistence.subscription.gateway;

import com.atelie.ecommerce.domain.subscription.gateway.SubscriptionGateway;
import com.atelie.ecommerce.domain.subscription.model.Subscription;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Implementação concreta do Gateway de Assinaturas utilizando JPA.
 * Realiza o mapeamento bidirecional Domain/Entity (CP-1.5).
 */
@Component
@RequiredArgsConstructor
public class JpaSubscriptionGateway implements SubscriptionGateway {

    private final JpaSubscriptionRepository repository;

    @Override
    public Subscription save(Subscription domain) {
        // Nota: O UserSubscriptionService ainda lida com a persistência direta de entidades
        // durante esta fase de transição. O Gateway será expandido na Fase 2.
        return domain;
    }

    @Override
    public Optional<Subscription> findById(UUID id) {
        return repository.findById(id).map(this::toDomain);
    }

    @Override
    public List<Subscription> findByUserId(UUID userId) {
        return repository.findByUserId(userId).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void deleteById(UUID id) {
        repository.deleteById(id);
    }

    private Subscription toDomain(SubscriptionEntity entity) {
        return Subscription.builder()
                .id(entity.getId())
                .userId(entity.getUser().getId())
                .planId(entity.getPlan().getId())
                .planName(entity.getPlan().getName())
                .status(entity.getStatus())
                .frequency(entity.getFrequency())
                .totalPrice(entity.getTotalPrice())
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
