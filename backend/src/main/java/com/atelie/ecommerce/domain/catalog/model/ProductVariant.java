package com.atelie.ecommerce.domain.catalog.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductVariant {
    private UUID id;
    private UUID productId;
    private String sku;
    private String gtin;
    private String name;
    private String description;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private Integer stockQuantity;
    private String color;
    private String size;
    private Boolean active;
    private Boolean isMain;
    private String imageUrl;
    private List<String> images;
    
    private BigDecimal weight;
    private BigDecimal height;
    private BigDecimal width;
    private BigDecimal length;
    
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
