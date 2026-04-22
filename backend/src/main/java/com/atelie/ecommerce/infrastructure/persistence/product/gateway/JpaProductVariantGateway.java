package com.atelie.ecommerce.infrastructure.persistence.product.gateway;

import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.catalog.gateway.ProductVariantGateway;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.mapper.ProductPersistenceMapper;

@Component
@RequiredArgsConstructor
public class JpaProductVariantGateway implements ProductVariantGateway {

	private final JpaProductVariantRepository variantRepository;
	private final ProductPersistenceMapper mapper;

	@Override
	public Optional<ProductVariant> findById(UUID variantId) {
		return variantRepository.findById(variantId).map(mapper::toDomainVariant);
	}
}
