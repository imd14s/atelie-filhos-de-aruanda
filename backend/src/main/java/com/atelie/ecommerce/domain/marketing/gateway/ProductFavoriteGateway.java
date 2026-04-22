package com.atelie.ecommerce.domain.marketing.gateway;

import java.util.List;
import java.util.UUID;

import com.atelie.ecommerce.application.dto.marketing.FavoriteRankingDTO;
import com.atelie.ecommerce.domain.marketing.model.ProductFavorite;

/** Porta de domínio para gestão de favoritos de produtos (CP-1.5). */
public interface ProductFavoriteGateway {
	List<ProductFavorite> findByUserId(UUID userId);

	ProductFavorite saveEntity(UUID userId, UUID productId, UUID variantId);

	void delete(UUID userId, UUID productId, UUID variantId);

	void deleteByUserId(UUID userId);

	boolean exists(UUID userId, UUID productId, UUID variantId);

	List<ProductFavorite> findRanking();

	List<FavoriteRankingDTO> findFavoriteRanking();
}
