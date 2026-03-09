package com.atelie.ecommerce.api.catalog.product.dto;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonProperty;

@Data
@Builder
public class ProductVariantResponse {
    private UUID id;
    private String sku;
    private String gtin;
    private BigDecimal price;
    private BigDecimal originalPrice;
    
    @JsonProperty("stock")
    private Integer stockQuantity;
    private String attributesJson;
    private String imageUrl;
    private List<String> images;
    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
