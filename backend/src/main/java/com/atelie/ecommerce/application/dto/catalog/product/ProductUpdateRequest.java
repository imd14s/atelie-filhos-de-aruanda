package com.atelie.ecommerce.application.dto.catalog.product;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import com.fasterxml.jackson.annotation.JsonProperty;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductUpdateRequest {

@NotBlank(message = "O título do produto é obrigatório.")
@Size(max = 255, message = "O título não pode exceder 255 caracteres.")
private String title;

public String getName() { return title; }
public void setName(String name) { this.title = name; }

private String description;

    @PositiveOrZero(message = "O preço não pode ser negativo.")
    private BigDecimal price;

    @PositiveOrZero(message = "O preço original não pode ser negativo.")
    private BigDecimal originalPrice;

    @JsonProperty("category")
    private UUID categoryId;

    @PositiveOrZero(message = "O peso não pode ser negativo.")
    private BigDecimal weight;

    @PositiveOrZero(message = "A altura não pode ser negativa.")
    private BigDecimal height;

    @PositiveOrZero(message = "A largura não pode ser negativa.")
    private BigDecimal width;

    @PositiveOrZero(message = "O comprimento não pode ser negativo.")
    private BigDecimal length;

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
        private String url;

        private String type;
        private Boolean isMain;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VariantRequest {
        @JsonProperty("id")
        private UUID id;

        @JsonProperty("sku")
        private String sku;

@NotBlank(message = "O título da variante é obrigatório.")
@Size(max = 255, message = "O título da variante não pode exceder 255 caracteres.")
private String title;

public String getName() { return title; }
public void setName(String name) { this.title = name; }

private String description;

        @PositiveOrZero(message = "O preço da variante não pode ser negativo.")
        private BigDecimal price;

        @PositiveOrZero(message = "O preço original da variante não pode ser negativo.")
        private BigDecimal originalPrice;

        @PositiveOrZero(message = "O estoque não pode ser negativo.")
        private Integer stock;

        @PositiveOrZero(message = "O peso da variante não pode ser negativo.")
        private BigDecimal weight;

        @PositiveOrZero(message = "A altura da variante não pode ser negativa.")
        private BigDecimal height;

        @PositiveOrZero(message = "A largura da variante não pode ser negativa.")
        private BigDecimal width;

        @PositiveOrZero(message = "O comprimento da variante não pode ser negativo.")
        private BigDecimal length;

        private String color;
        private String size;
        private String imageUrl;
        private List<MediaItem> media;
        private Boolean isMain;
    }
}