package com.atelie.ecommerce.domain.subscription.gateway;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.subscription.model.SubscriptionPlan;

/**
 * Porto (Port) para Gestão de Planos de Assinatura.
 */
public interface SubscriptionPlanGateway {

    /**
     * Busca um plano pelo seu ID.
     */
    Optional<SubscriptionPlan> findById(UUID id);

    /**
     * Lista todos os planos de assinatura.
     */
    List<SubscriptionPlan> findAll();

    /**
     * Lista todos os planos de assinatura ativos.
     */
    List<SubscriptionPlan> findActive();

    /**
     * Salva ou atualiza um plano de assinatura.
     */
    SubscriptionPlan save(SubscriptionPlan plan);

    /**
     * Remove um plano de assinatura pelo seu ID.
     */
    void deleteById(UUID id);
}
