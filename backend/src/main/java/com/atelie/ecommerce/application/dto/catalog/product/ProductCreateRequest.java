package com.atelie.ecommerce.application.dto.catalog.product;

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
 * DTO para criação de um novo produto (POST /api/products).
 * O ID do produto não é aceito, pois é gerado pelo servidor.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductCreateRequest {

    @NotNull(message = "A categoria é obrigatória.")
    @JsonProperty("category")
    private UUID categoryId;

    @NotNull(message = "O campo ativo é obrigatório.")
    private Boolean active;

    private List<VariantRequest> variants;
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

        public String getUrl() { return url; }
        public String getType() { return type; }
        public Boolean getIsMain() { return isMain != null && isMain; }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VariantRequest {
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

        public UUID getId() { return null; }
        public String getSku() { return sku; }
        public String getName() { return name; }
        public String getDescription() { return description; }
        public BigDecimal getPrice() { return price; }
        public BigDecimal getOriginalPrice() { return originalPrice; }
        public Integer getStock() { return stock; }
        public BigDecimal getWeight() { return weight; }
        public BigDecimal getHeight() { return height; }
        public BigDecimal getWidth() { return width; }
        public BigDecimal getLength() { return length; }
        public String getColor() { return color; }
        public String getSize() { return size; }
        public String getImageUrl() { return imageUrl; }
        public List<MediaItem> getMedia() { return media; }
        public Boolean getIsMain() { return isMain != null && isMain; }
    }
}