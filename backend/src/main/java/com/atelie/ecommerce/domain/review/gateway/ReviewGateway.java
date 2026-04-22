package com.atelie.ecommerce.domain.review.gateway;


import java.util.UUID;
/**
 * Porto (Port) para Gestão de Avaliações de Produtos.
 */
public interface ReviewGateway {

    /**
     * Remove todas as avaliações de um usuário específico.
     */
    void deleteByUserId(UUID userId);

    /**
     * Remove uma avaliação específica pelo seu ID.
     */
    void deleteById(UUID id);
}
