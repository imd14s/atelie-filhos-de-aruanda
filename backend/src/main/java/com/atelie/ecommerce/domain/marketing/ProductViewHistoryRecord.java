package com.atelie.ecommerce.domain.marketing;

import java.time.LocalDateTime;
import java.util.UUID;

import com.atelie.ecommerce.domain.catalog.model.Product;

/**
 * Modelo de domínio enriquecido para um item do histórico de visualizações.
 * Contém o histórico bruto e o produto hidratado de domínio.
 */
public record ProductViewHistoryRecord(
    UUID userId,
    UUID productId,
    Product product,
    LocalDateTime viewedAt
) {
}
