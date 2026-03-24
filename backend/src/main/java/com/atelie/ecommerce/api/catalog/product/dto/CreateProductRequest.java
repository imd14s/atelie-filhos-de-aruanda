package com.atelie.ecommerce.api.catalog.product.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateProductRequest {

    @NotNull(message = "categoryId is required")
    @JsonProperty("category")
    private UUID categoryId;

    @NotNull(message = "active is required")
    private Boolean active;

    private List<VariantRequest> variants;
    private List<UUID> marketplaceIds;
    private UUID parentVariantId;
    private Boolean alertEnabled;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MediaItem {
        private String url;
        private String type;
        private Boolean isMain;

        public String url() { return url; }
        public String type() { return type; }
        public Boolean isMain() { return isMain != null && isMain; }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VariantRequest {
        private UUID id;
        private String sku;
        
        @JsonProperty("title")
        @jakarta.validation.constraints.Size(max = 255, message = "O título do produto ou variante não pode exceder 255 caracteres")
        private String name;
        
        private String description;
        private java.math.BigDecimal price;
        private java.math.BigDecimal originalPrice;
        private Integer stock;
        private java.math.BigDecimal weight;
        private java.math.BigDecimal height;
        private java.math.BigDecimal width;
        private java.math.BigDecimal length;
        private String color;
        private String size;
        private String imageUrl;
        private java.util.List<MediaItem> media;
        private Boolean isMain;
        
        // Mantendo compatibilidade com código que usa estilo record (accessor methods)
        public UUID id() { return id; }
        public String sku() { return sku; }
        public String name() { return name; }
        public String description() { return description; }
        public java.math.BigDecimal price() { return price; }
        public java.math.BigDecimal originalPrice() { return originalPrice; }
        public Integer stock() { return stock; }
        public java.math.BigDecimal weight() { return weight; }
        public java.math.BigDecimal height() { return height; }
        public java.math.BigDecimal width() { return width; }
        public java.math.BigDecimal length() { return length; }
        public String color() { return color; }
        public String size() { return size; }
        public String imageUrl() { return imageUrl; }
        public java.util.List<MediaItem> media() { return media; }
        public Boolean isMain() { return isMain != null && isMain; }
    }
}
