package com.atelie.ecommerce.application.service.marketing;

import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.dto.marketing.FavoriteRankingDTO;
import com.atelie.ecommerce.domain.marketing.gateway.ProductFavoriteGateway;
import com.atelie.ecommerce.domain.marketing.model.ProductFavorite;

/**
 * Serviço de aplicação para gestão de favoritos (CP-1.5). Desacoplado da
 * infraestrutura, utiliza o gateway (Porta de Domínio).
 */
@Service
@RequiredArgsConstructor
public class ProductFavoriteService {

	private final ProductFavoriteGateway favoriteGateway;

	@Transactional(readOnly = true)
	public List<ProductFavorite> findByUserId(UUID userId) {
		return favoriteGateway.findByUserId(userId);
	}

	@Transactional
	public ProductFavorite toggleFavorite(UUID userId, UUID productId, UUID variantId) {
		if (favoriteGateway.exists(userId, productId, variantId)) {
			favoriteGateway.delete(userId, productId, variantId);
			return null;
		} else {
			return favoriteGateway.saveEntity(userId, productId, variantId);
		}
	}

	@Transactional(readOnly = true)
	public List<ProductFavorite> getRanking() {
		return favoriteGateway.findRanking();
	}

	@Transactional(readOnly = true)
	public List<FavoriteRankingDTO> getRankingDTO() {
		return favoriteGateway.findFavoriteRanking();
	}

	@Transactional
	public void removeFavorite(UUID userId, UUID productId, UUID variantId) {
		favoriteGateway.delete(userId, productId, variantId);
	}
}
