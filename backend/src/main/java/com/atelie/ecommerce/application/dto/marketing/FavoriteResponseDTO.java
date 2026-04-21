package com.atelie.ecommerce.application.dto.marketing;

import com.atelie.ecommerce.application.dto.catalog.product.ProductResponse;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;



public record FavoriteResponseDTO(
        UUID userId,
        UUID productId,
        UUID variantId,
        String productName,
        String productImage,
        BigDecimal productPrice,
        ProductResponse product,
        LocalDateTime createdAt
) {}