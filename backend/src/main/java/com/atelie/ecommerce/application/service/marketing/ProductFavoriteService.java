package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.api.marketing.dto.FavoriteRankingDTO;
import com.atelie.ecommerce.domain.marketing.model.ProductFavorite;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductFavoriteRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.ProductFavoriteEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductFavoriteService {

    private final JpaProductFavoriteRepository favoriteRepository;
    private final JpaProductRepository productRepository;
    private final JpaUserRepository userRepository;

    @Transactional(readOnly = true)
    public List<ProductFavorite> findByUserId(UUID userId) {
        return favoriteRepository.findDistinctByUserId(userId).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Transactional
    public ProductFavorite toggleFavorite(UUID userId, UUID productId) {
        var id = new ProductFavoriteEntity.FavoriteId(userId, productId);
        var existing = favoriteRepository.findById(id);

        if (existing.isPresent()) {
            favoriteRepository.deleteById(id);
            return null;
        } else {
            ProductEntity product = productRepository.findById(productId)
                    .orElseThrow(() -> new com.atelie.ecommerce.api.common.exception.NotFoundException("Product not found"));
            UserEntity user = userRepository.findById(userId)
                    .orElseThrow(() -> new com.atelie.ecommerce.api.common.exception.NotFoundException("User not found"));

            ProductFavoriteEntity favorite = ProductFavoriteEntity.builder()
                    .id(id)
                    .product(product)
                    .user(user)
                    .build();

            return toDomain(favoriteRepository.save(favorite));
        }
    }

    @Transactional(readOnly = true)
    public List<FavoriteRankingDTO> getRanking() {
        List<FavoriteRankingDTO> ranking = favoriteRepository.findFavoriteRanking();

        return ranking.stream().map(dto -> {
            if (dto.productImage() == null || dto.productImage().isBlank()) {
                return productRepository.findById(dto.productId())
                        .map(p -> new FavoriteRankingDTO(
                                dto.productId(),
                                dto.productName(),
                                (p.getImages() != null && !p.getImages().isEmpty()) ? p.getFirstImageUrl() : null,
                                dto.productPrice(),
                                dto.favCount()))
                        .orElse(dto);
            }
            return dto;
        }).collect(Collectors.toList());
    }

    @Transactional
    public void removeFavorite(UUID userId, UUID productId) {
        favoriteRepository.deleteById(new ProductFavoriteEntity.FavoriteId(userId, productId));
    }

    private ProductFavorite toDomain(ProductFavoriteEntity entity) {
        String productImage = null;
        if (entity.getProduct().getImages() != null && !entity.getProduct().getImages().isEmpty()) {
            productImage = entity.getProduct().getFirstImageUrl();
        }

        return ProductFavorite.builder()
                .userId(entity.getUser().getId())
                .productId(entity.getProduct().getId())
                .productName(entity.getProduct().getName())
                .productImage(productImage)
                .productPrice(entity.getProduct().getPrice())
                .createdAt(entity.getCreatedAt())
                .build();
    }
}
