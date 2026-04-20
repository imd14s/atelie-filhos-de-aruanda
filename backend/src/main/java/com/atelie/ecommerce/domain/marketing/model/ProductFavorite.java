package com.atelie.ecommerce.domain.marketing.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductFavorite {
    private UUID userId;
    private UUID productId;
    private UUID variantId;
    private String productName;
    private String productImage;
    private java.math.BigDecimal productPrice;
    private LocalDateTime createdAt;
}
