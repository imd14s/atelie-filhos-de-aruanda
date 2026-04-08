package com.atelie.ecommerce.application.dto.catalog.product;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.ArrayList;
import java.util.UUID;

@Data
@Builder
public class ProductVariantResponse {
    private UUID id;
    private String sku;
    private String gtin;
    private BigDecimal price;
    private BigDecimal originalPrice;
    @JsonProperty("title")
    private String name;
    private String description;
    
    @JsonProperty("stock")
    private Integer stockQuantity;
    private String color;
    private String size;
    private String imageUrl;
    private List<String> images;
    private List<ProductMediaResponse> media;
    private BigDecimal weight;
    private BigDecimal height;
    private BigDecimal width;
    private BigDecimal length;
    private Boolean active;
    private Boolean isMain;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
