package com.atelie.ecommerce.domain.marketing.gateway;

import com.atelie.ecommerce.domain.marketing.model.ProductFavorite;
import java.util.List;
import java.util.UUID;

/**
 * Porta de domínio para gestão de favoritos de produtos (CP-1.5).
 */
public interface ProductFavoriteGateway {
    List<ProductFavorite> findByUserId(UUID userId);
    ProductFavorite save(UUID userId, UUID productId);
    void delete(UUID userId, UUID productId);
    void deleteByUserId(UUID userId);
    boolean exists(UUID userId, UUID productId);
    List<com.atelie.ecommerce.api.marketing.dto.FavoriteRankingDTO> findRanking();
}
