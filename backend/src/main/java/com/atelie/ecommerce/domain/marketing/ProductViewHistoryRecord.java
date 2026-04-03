package com.atelie.ecommerce.domain.marketing;

import com.atelie.ecommerce.domain.catalog.model.Product;
import java.time.LocalDateTime;
import java.util.UUID;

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
