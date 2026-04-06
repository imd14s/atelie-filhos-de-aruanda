package com.atelie.ecommerce.domain.marketing.model;

import java.math.BigDecimal;
import java.util.UUID;

public record FavoriteRankingResult(
        UUID productId,
        String productName,
        String productImage,
        BigDecimal productPrice,
        long favCount) {
}
