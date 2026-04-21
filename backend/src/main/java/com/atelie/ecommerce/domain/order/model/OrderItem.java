package com.atelie.ecommerce.domain.order.model;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderItem {
    private String id;
    private String productId;
    private String productVariantId;
    private String productName;
    private String productImage;
    private String sku;
    private Integer quantity;
    private BigDecimal price;
    private BigDecimal discount;
}
