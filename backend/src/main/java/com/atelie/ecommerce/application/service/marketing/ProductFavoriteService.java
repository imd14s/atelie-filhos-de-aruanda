package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.api.marketing.dto.FavoriteRankingDTO;
import com.atelie.ecommerce.domain.marketing.gateway.ProductFavoriteGateway;
import com.atelie.ecommerce.domain.marketing.model.ProductFavorite;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Serviço de aplicação para gestão de favoritos (CP-1.5).
 * Desacoplado da infraestrutura, utiliza o gateway (Porta de Domínio).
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
    public ProductFavorite toggleFavorite(UUID userId, UUID productId) {
        if (favoriteGateway.exists(userId, productId)) {
            favoriteGateway.delete(userId, productId);
            return null;
        } else {
            return favoriteGateway.save(userId, productId);
        }
    }

    @Transactional(readOnly = true)
    public List<FavoriteRankingDTO> getRanking() {
        return favoriteGateway.findRanking().stream()
            .map(pf -> new FavoriteRankingDTO(
                pf.getProductId(),
                pf.getProductName(),
                pf.getProductImage(),
                pf.getProductPrice(),
                0L
            ))
            .toList();
    }

    @Transactional
    public void removeFavorite(UUID userId, UUID productId) {
        favoriteGateway.delete(userId, productId);
    }
}
