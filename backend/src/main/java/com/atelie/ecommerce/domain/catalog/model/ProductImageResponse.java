package com.atelie.ecommerce.domain.catalog.model;

import java.util.UUID;

/** Value Object para resposta de upload de imagem de produto. */
public record ProductImageResponse(UUID imageId, String imageUrl) {
 public static ProductImageResponse ofUrl(String imageUrl) {
  return new ProductImageResponse(UUID.randomUUID(), imageUrl);
 }
}
