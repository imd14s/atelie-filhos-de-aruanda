package com.atelie.ecommerce.api.catalog.product.dto;

import com.atelie.ecommerce.api.admin.dto.ServiceProviderResponse;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.ArrayList;
import com.fasterxml.jackson.annotation.JsonProperty;

@Data
@Builder
public class ProductResponse {
    private UUID id;
    
    @JsonProperty("title")
    private String name;
    
    private String description;
    
    private BigDecimal price;
    private BigDecimal originalPrice;
    private BigDecimal lastNotifiedPrice;
    
    @JsonProperty("stock")
    private Integer stockQuantity;
    
    private BigDecimal weight;
    private BigDecimal height;
    private BigDecimal width;
    private BigDecimal length;
    private String imageUrl;
    
    @JsonProperty("discountPercentage")
    private Integer discountPercentage;
    
    @JsonProperty("category")
    private UUID categoryId;
    private List<String> images;
    private List<ProductMediaResponse> media;
    private List<ProductVariantResponse> variants;
    private List<UUID> marketplaceIds;
    private Boolean active;
    private Boolean alertEnabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String slug;
    private UUID parentVariantId;
}
