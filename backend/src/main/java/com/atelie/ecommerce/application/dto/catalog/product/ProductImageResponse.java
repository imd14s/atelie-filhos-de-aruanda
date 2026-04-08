package com.atelie.ecommerce.application.dto.catalog.product;

import java.util.UUID;

/**
 * DTO imutável para resposta de upload de imagem de produto.
 * Substitui o uso de Map genérico para garantir conformidade RESTful.
 */
public record ProductImageResponse(
    UUID id,
    String url
) {
    public static ProductImageResponse of(String url) {
        return new ProductImageResponse(UUID.randomUUID(), url);
    }
}
