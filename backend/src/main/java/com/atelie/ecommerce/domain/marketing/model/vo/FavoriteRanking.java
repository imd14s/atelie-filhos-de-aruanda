package com.atelie.ecommerce.domain.marketing.model.vo;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * VO de domínio para representar o ranking de produtos favoritos.
 */
public record FavoriteRanking(UUID productId, String productName, String productImage, BigDecimal productPrice,
		long favCount) {
}
