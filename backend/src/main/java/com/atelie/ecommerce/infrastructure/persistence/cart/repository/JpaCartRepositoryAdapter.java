package com.atelie.ecommerce.infrastructure.persistence.cart.repository;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.cart.model.Cart;
import com.atelie.ecommerce.domain.cart.model.CartItem;
import com.atelie.ecommerce.domain.cart.repository.CartRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.cart.CartEntity;
import com.atelie.ecommerce.infrastructure.persistence.cart.CartItemEntity;
import com.atelie.ecommerce.infrastructure.persistence.cart.JpaCartItemRepository;
import com.atelie.ecommerce.infrastructure.persistence.cart.JpaCartRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;

@Component
@RequiredArgsConstructor
public class JpaCartRepositoryAdapter implements CartRepository {

    private final JpaCartRepository jpaCartRepository;
    private final JpaCartItemRepository jpaCartItemRepository;
    private final JpaUserRepository jpaUserRepository;
    private final JpaProductRepository jpaProductRepository;
    private final JpaProductVariantRepository jpaProductVariantRepository;

    @Override
    public Optional<Cart> findByUserId(UUID userId) {
        return jpaCartRepository.findByUserId(userId).map(this::toDomain);
    }

    @Override
    public Cart save(Cart cart) {
        CartEntity entity = toEntity(cart);
        CartEntity saved = jpaCartRepository.save(entity);
        return toDomain(saved);
    }

    @Override
    public void deleteByUserId(UUID userId) {
        jpaCartRepository.deleteByUserId(userId);
    }

    private Cart toDomain(CartEntity entity) {
        return Cart.builder()
                .id(entity.getId())
                .userId(entity.getUser().getId())
                .items(entity.getItems().stream()
                        .map(this::itemToDomain)
                        .collect(Collectors.toList()))
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private CartItem itemToDomain(CartItemEntity entity) {
        return CartItem.builder()
                .id(entity.getId())
                .cartId(entity.getCart().getId())
                .productId(entity.getProduct().getId())
                .variantId(entity.getVariant().getId())
                .productName(entity.getProduct().getName())
                .quantity(entity.getQuantity())
                .addedAt(entity.getAddedAt())
                .build();
    }

    private CartEntity toEntity(Cart cart) {
        UserEntity user = jpaUserRepository.findById(cart.getUserId())
                .orElseThrow(() -> new RuntimeException("User not found: " + cart.getUserId()));

        CartEntity entity = jpaCartRepository.findById(cart.getId() != null ? cart.getId() : UUID.randomUUID())
                .orElse(new CartEntity());
        
        if (entity.getId() == null && cart.getId() != null) {
            entity.setId(cart.getId());
        }
        
        entity.setUser(user);
        
        // Map items
        entity.getItems().clear();
        if (cart.getItems() != null) {
            entity.getItems().addAll(cart.getItems().stream()
                    .map(item -> itemToEntity(item, entity))
                    .collect(Collectors.toList()));
        }
        
        return entity;
    }

    private CartItemEntity itemToEntity(CartItem item, CartEntity cartEntity) {
        ProductEntity product = jpaProductRepository.findById(item.getProductId())
                .orElseThrow(() -> new RuntimeException("Product not found: " + item.getProductId()));
        ProductVariantEntity variant = jpaProductVariantRepository.findById(item.getVariantId())
                .orElseThrow(() -> new RuntimeException("Variant not found: " + item.getVariantId()));

        return CartItemEntity.builder()
                .id(item.getId())
                .cart(cartEntity)
                .product(product)
                .variant(variant)
                .quantity(item.getQuantity())
                .addedAt(item.getAddedAt())
                .build();
    }
}
