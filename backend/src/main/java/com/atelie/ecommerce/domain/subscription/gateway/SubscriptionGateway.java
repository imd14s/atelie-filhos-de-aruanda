package com.atelie.ecommerce.domain.subscription.gateway;

import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.subscription.model.Subscription;

/**
 * Porta de domínio para gestão de assinaturas de clubes/planos (CP-1.5).
 * Desacopla a aplicação da persistência JPA.
 */
public interface SubscriptionGateway {
	Subscription saveEntity(Subscription subscription);

 Optional<Subscription> findById(UUID identifier);

 void deleteById(UUID identifier);
}
