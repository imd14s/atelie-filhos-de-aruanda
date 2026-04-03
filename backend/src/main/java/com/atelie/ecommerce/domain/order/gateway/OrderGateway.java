package com.atelie.ecommerce.domain.order.gateway;

import java.util.UUID;

/**
 * Porto (Port) para Gestão de Pedidos.
 */
public interface OrderGateway {

    /**
     * Anonimiza os pedidos associados a um usuário (nullify userId).
     * Garante a integridade histórica de vendas após exclusão de conta.
     */
    void nullifyUserId(UUID userId);
}
