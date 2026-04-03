package com.atelie.ecommerce.domain.subscription.gateway;

import com.atelie.ecommerce.domain.subscription.model.Subscription;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Porta de domínio para gestão de assinaturas de clubes/planos (CP-1.5).
 * Desacopla a aplicação da persistência JPA.
 */
public interface SubscriptionGateway {
    Subscription save(Subscription subscription);
    Optional<Subscription> findById(UUID id);
    List<Subscription> findByUserId(UUID userId);
    void deleteById(UUID id);
}
