package com.atelie.ecommerce.domain.marketing.gateway;

import java.util.UUID;

/**
 * Porto (Port) para Gestão de Perguntas de Clientes sobre Produtos.
 */
public interface ProductQuestionGateway {

    /**
     * Remove todas as perguntas associadas a um usuário específico.
     */
    void deleteByUserId(UUID userId);
}
