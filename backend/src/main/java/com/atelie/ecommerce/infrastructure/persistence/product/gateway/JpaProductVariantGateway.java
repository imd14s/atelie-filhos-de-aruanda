package com.atelie.ecommerce.infrastructure.persistence.product.gateway;

import com.atelie.ecommerce.domain.catalog.gateway.ProductVariantGateway;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.mapper.ProductPersistenceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class JpaProductVariantGateway implements ProductVariantGateway {

    private final JpaProductVariantRepository variantRepository;
    private final ProductPersistenceMapper mapper;

    @Override
    public Optional<ProductVariant> findById(UUID id) {
        return variantRepository.findById(id).map(mapper::toDomainVariant);
    }
}
