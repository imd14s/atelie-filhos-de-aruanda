package com.atelie.ecommerce.domain.subscription.gateway;

import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.subscription.model.SubscriptionPlan;

/** Porto (Port) para Gestão de Planos de Assinatura. */
public interface SubscriptionPlanGateway {

	/** Busca um plano pelo seu ID. */
 Optional<SubscriptionPlan> findById(UUID identifier);

 void deleteById(UUID identifier);
}
