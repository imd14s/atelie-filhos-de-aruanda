package com.atelie.ecommerce.domain.catalog.model;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Value Object para resposta de upload de imagem de produto. */
public record ProductImageResponse(
    @JsonProperty("imageId") UUID imageId,
    @JsonProperty("imageUrl") String imageUrl
) {
  public static ProductImageResponse ofUrl(String imageUrl) {
    return new ProductImageResponse(UUID.randomUUID(), imageUrl);
  }
}
