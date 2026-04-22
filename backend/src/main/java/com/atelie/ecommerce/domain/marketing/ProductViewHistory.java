package com.atelie.ecommerce.domain.marketing;


import java.time.LocalDateTime;
import java.util.UUID;
/**
 * Modelo de domínio para o histórico de visualização de produtos.
 * Representa uma entrada do histórico de navegação do usuário.
 */
public record ProductViewHistory(
    UUID userId,
    UUID productId,
    LocalDateTime viewedAt
) {}
