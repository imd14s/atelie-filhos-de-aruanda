package com.atelie.ecommerce.domain.catalog.model;


import java.util.UUID;
/**
 * Value Object para resposta de upload de imagem de produto.
 */
public record ProductImageResponse(
    UUID id,
    String url
) {
    public static ProductImageResponse of(String url) {
        return new ProductImageResponse(UUID.randomUUID(), url);
    }
}