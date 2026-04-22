package com.atelie.ecommerce.domain.subscription.gateway;

import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.subscription.model.SubscriptionPlan;

/** Porto (Port) para Gestão de Planos de Assinatura. */
public interface SubscriptionPlanGateway {

	/** Busca um plano pelo seu ID. */
	Optional<SubscriptionPlan> findById(UUID identifier);

	/** Lista todos os planos. */
	java.util.List<SubscriptionPlan> findAll();

	/** Lista apenas os planos ativos. */
	java.util.List<SubscriptionPlan> findActive();

	/** Salva ou atualiza um plano de assinatura. */
	SubscriptionPlan saveEntity(SubscriptionPlan domain);

	void deleteById(UUID identifier);
}
