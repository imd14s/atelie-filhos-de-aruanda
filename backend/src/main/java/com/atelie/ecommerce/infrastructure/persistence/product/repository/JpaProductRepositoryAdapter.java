package com.atelie.ecommerce.infrastructure.persistence.product.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.catalog.repository.ProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

@Component
@RequiredArgsConstructor
public class JpaProductRepositoryAdapter implements ProductRepository {

	private final JpaProductRepository jpaProductRepository;

	@Override
	public Optional<Product> findById(UUID productId) {
		return jpaProductRepository.findById(productId).map(entity -> toDomain(entity));
	}

	@Override
	public List<Product> findAll() {
		return jpaProductRepository.findAll().stream().map(entity -> toDomain(entity)).collect(Collectors.toList());
	}

	@Override
	public Product save(Product product) {
		// Full implementation would require mapping back to ProductEntity
		// For now, focusing on read/use for Cart refactoring
		throw new UnsupportedOperationException("Save not implemented in adapter yet");
	}

	@Override
	public void deleteById(UUID productId) {
		jpaProductRepository.deleteById(productId);
	}

	private Product toDomain(ProductEntity entity) {
		List<ProductVariant> variants = entity.getVariants() != null
				? entity.getVariants().stream()
						.map(variant -> ProductVariant.builder().id(variant.getId()).sku(variant.getSku()).gtin(variant.getGtin())
								.title(variant.getTitle()).description(variant.getDescription()).price(variant.getPrice())
								.originalPrice(variant.getOriginalPrice()).stock(variant.getStock()).color(variant.getColor())
								.size(variant.getSize()).active(variant.getActive()).isMain(variant.getIsMain())
								.imageUrl(variant.getImageUrl()).weight(variant.getWeight()).height(variant.getHeight())
								.width(variant.getWidth()).length(variant.getLength()).createdAt(variant.getCreatedAt())
								.updatedAt(variant.getUpdatedAt()).build())
						.collect(Collectors.toList())
				: java.util.Collections.emptyList();

		List<com.atelie.ecommerce.domain.catalog.model.ProductMedia> media = entity.getMedia() != null
				? entity.getMedia().stream()
						.map(mediaItem -> com.atelie.ecommerce.domain.catalog.model.ProductMedia.builder()
								.url(mediaItem.getUrl()).type(mediaItem.getType()).isMain(mediaItem.getIsCover()).build())
						.collect(Collectors.toList())
				: java.util.Collections.emptyList();

		return Product.builder().id(entity.getId()).active(entity.isActive())
				.variants(variants).media(media).build();
	}
}
