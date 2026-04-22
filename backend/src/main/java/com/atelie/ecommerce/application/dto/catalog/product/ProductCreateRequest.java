package com.atelie.ecommerce.application.dto.catalog.product;


import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
/**
 * DTO para criação de um novo produto (POST /api/products).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductCreateRequest {

    @NotBlank(message = "O título do produto é obrigatório.")
    @Size(max = 255, message = "O título não pode exceder 255 caracteres.")
    private String name;

    private String description;

    @NotNull(message = "O preço é obrigatório.")
    @PositiveOrZero(message = "O preço não pode ser negativo.")
    private BigDecimal price;

    @PositiveOrZero(message = "O preço original não pode ser negativo.")
    private BigDecimal originalPrice;

    @NotNull(message = "A categoria é obrigatória.")
    @JsonProperty("category")
    private UUID categoryId;

    @NotNull(message = "O peso é obrigatório.")
    @PositiveOrZero(message = "O peso não pode ser negativo.")
    private BigDecimal weight;

    @NotNull(message = "A altura é obrigatória.")
    @PositiveOrZero(message = "A altura não pode ser negativa.")
    private BigDecimal height;

    @NotNull(message = "A largura é obrigatória.")
    @PositiveOrZero(message = "A largura não pode ser negativa.")
    private BigDecimal width;

    @NotNull(message = "O comprimento é obrigatório.")
    @PositiveOrZero(message = "O comprimento não pode ser negativo.")
    private BigDecimal length;

    @NotNull(message = "O campo ativo é obrigatório.")
    private Boolean active;

    @Valid
    private List<VariantRequest> variants;
    
    private UUID parentVariantId;
    private Boolean alertEnabled;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MediaItem {
        @JsonProperty("url")
    private String mediaUrl;
        private String type;
        private Boolean isMain;

        public String getUrl() { return mediaUrl; }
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
        @NotBlank(message = "O título da variante é obrigatório.")
        @Size(max = 255, message = "O título da variante não pode exceder 255 caracteres.")
        private String name;
        
        private String description;
        
        @NotNull(message = "O preço da variante é obrigatório.")
        @PositiveOrZero(message = "O preço da variante não pode ser negativo.")
        private BigDecimal price;
        
        @PositiveOrZero(message = "O preço original da variante não pode ser negativo.")
        private BigDecimal originalPrice;
        
        @NotNull(message = "O estoque da variante é obrigatório.")
        @PositiveOrZero(message = "O estoque não pode ser negativo.")
        private Integer stock;
        
        @NotNull(message = "O peso da variante é obrigatório.")
        @PositiveOrZero(message = "O peso da variante não pode ser negativo.")
        private BigDecimal weight;
        
        @NotNull(message = "A altura da variante é obrigatória.")
        @PositiveOrZero(message = "A altura da variante não pode ser negativa.")
        private BigDecimal height;
        
        @NotNull(message = "A largura da variante é obrigatória.")
        @PositiveOrZero(message = "A largura da variante não pode ser negativa.")
        private BigDecimal width;
        
        @NotNull(message = "O comprimento da variante é obrigatório.")
        @PositiveOrZero(message = "O comprimento da variante não pode ser negativo.")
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