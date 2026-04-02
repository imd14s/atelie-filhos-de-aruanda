package com.atelie.ecommerce.api.catalog.product.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * DTO para atualização de um produto existente (PUT /api/products/{id}).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductUpdateRequest {

    @NotNull(message = "A categoria é obrigatória.")
    @JsonProperty("category")
    private UUID categoryId;

    @NotNull(message = "O campo ativo é obrigatório.")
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

        // Accessors estilo record para compatibilidade
        public String url() { return url; }
        public String type() { return type; }
        public Boolean isMain() { return isMain != null && isMain; }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VariantRequest {
        private UUID id; // ID Único e Imutável da variante
        private String sku;
        
        @JsonProperty("title")
        @Size(max = 255, message = "O título da variante não pode exceder 255 caracteres.")
        private String name;
        
        private String description;
        private BigDecimal price;
        private BigDecimal originalPrice;
        private Integer stock;
        private BigDecimal weight;
        private BigDecimal height;
        private BigDecimal width;
        private BigDecimal length;
        private String color;
        private String size;
        private String imageUrl;
        private List<MediaItem> media;
        private Boolean isMain;
        
        // Accessors estilo record para compatibilidade
        public UUID id() { return id; }
        public String sku() { return sku; }
        public String name() { return name; }
        public String description() { return description; }
        public BigDecimal price() { return price; }
        public BigDecimal originalPrice() { return originalPrice; }
        public Integer stock() { return stock; }
        public BigDecimal weight() { return weight; }
        public BigDecimal height() { return height; }
        public BigDecimal width() { return width; }
        public BigDecimal length() { return length; }
        public String color() { return color; }
        public String size() { return size; }
        public String imageUrl() { return imageUrl; }
        public List<MediaItem> media() { return media; }
        public Boolean isMain() { return isMain != null && isMain; }
    }
}
