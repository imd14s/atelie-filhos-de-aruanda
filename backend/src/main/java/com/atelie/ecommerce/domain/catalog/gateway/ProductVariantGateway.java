package com.atelie.ecommerce.domain.catalog.gateway;

import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.catalog.model.ProductVariant;

/**
 * Porto (Port) para Gestão de Variantes de Produto.
 */

/**
 * Porto (Port) para Gestão de Variantes de Produto.
 */
public interface ProductVariantGateway {

    /**
     * Busca uma variante pelo seu ID.
     */
    Optional<ProductVariant> findById(UUID id);
}
