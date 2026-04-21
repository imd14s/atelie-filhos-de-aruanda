package com.atelie.ecommerce.infrastructure.persistence.marketing.gateway;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import com.atelie.ecommerce.application.dto.marketing.FavoriteRankingDTO;
import com.atelie.ecommerce.domain.marketing.gateway.ProductFavoriteGateway;
import com.atelie.ecommerce.domain.marketing.model.ProductFavorite;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductFavoriteRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.ProductFavoriteEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;

@Component
@RequiredArgsConstructor
public class JpaProductFavoriteGateway implements ProductFavoriteGateway {

    private final JpaProductFavoriteRepository repository;
    private final JpaProductRepository productRepository;
    private final JpaUserRepository userRepository;

    @Override
    public List<ProductFavorite> findByUserId(UUID userId) {
        return repository.findDistinctByUserId(userId).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

@Override
    public ProductFavorite save(UUID userId, UUID productId, UUID variantId) {
        var id = new ProductFavoriteEntity.FavoriteId(userId, productId, variantId);
        var product = productRepository.findById(productId).orElseThrow();
        var user = userRepository.findById(userId).orElseThrow();

        ProductFavoriteEntity entity = ProductFavoriteEntity.builder()
                .id(id)
                .product(product)
                .user(user)
                .build();

        return toDomain(repository.save(entity));
    }

    @Override
    public void delete(UUID userId, UUID productId, UUID variantId) {
        repository.deleteById(new ProductFavoriteEntity.FavoriteId(userId, productId, variantId));
    }

    @Override
    public boolean exists(UUID userId, UUID productId, UUID variantId) {
        return repository.existsById(new ProductFavoriteEntity.FavoriteId(userId, productId, variantId));
    }

    @Override
    public void deleteByUserId(UUID userId) {
        repository.deleteByUserId(userId);
    }

	@Override
	public List<ProductFavorite> findRanking() {
		return repository.findFavoriteRanking().stream()
			.map(dto -> ProductFavorite.builder()
				.productId(dto.productId())
				.productName(dto.productName())
				.productImage(dto.productImage())
				.productPrice(dto.productPrice())
				.build())
			.toList();
	}

	@Override
	public List<FavoriteRankingDTO> findFavoriteRanking() {
		return repository.findFavoriteRanking();
	}

	private ProductFavorite toDomain(ProductFavoriteEntity entity) {
        String productImage = null;
        if (entity.getProduct().getImages() != null && !entity.getProduct().getImages().isEmpty()) {
            productImage = entity.getProduct().getFirstImageUrl();
        }

        return ProductFavorite.builder()
                .userId(entity.getUser().getId())
                .productId(entity.getProduct().getId())
                .variantId(entity.getId().getVariantId())
                .productName(entity.getProduct().getName())
                .productImage(productImage)
                .productPrice(entity.getProduct().getPrice())
                .createdAt(entity.getCreatedAt())
                .build();
    }
}
