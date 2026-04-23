package com.atelie.ecommerce.domain.marketing.gateway;

import java.util.List;
import java.util.UUID;

import com.atelie.ecommerce.domain.marketing.model.ProductFavorite;
import com.atelie.ecommerce.domain.marketing.model.vo.FavoriteRanking;

/** Porta de domínio para gestão de favoritos de produtos (CP-1.5). */
public interface ProductFavoriteGateway {
	List<ProductFavorite> findByUserId(UUID userId);

	ProductFavorite save(UUID userId, UUID productId, UUID variantId);

	void delete(UUID userId, UUID productId, UUID variantId);

	void deleteByUserId(UUID userId);

	boolean exists(UUID userId, UUID productId, UUID variantId);

	List<ProductFavorite> findRanking();

	List<FavoriteRanking> findFavoriteRanking();
}
