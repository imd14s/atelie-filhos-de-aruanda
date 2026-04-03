package com.atelie.ecommerce.domain.catalog.gateway;

import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import java.util.Optional;
import java.util.UUID;

/**
 * Porto (Port) para Gestão de Variantes de Produto.
 */
public interface ProductVariantGateway {

    /**
     * Busca uma variante pelo seu ID.
     */
    Optional<ProductVariant> findById(UUID id);
}
