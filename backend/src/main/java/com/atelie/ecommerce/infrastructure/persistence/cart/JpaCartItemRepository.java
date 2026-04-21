package com.atelie.ecommerce.infrastructure.persistence.cart;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.atelie.ecommerce.infrastructure.persistence.cart.CartItemEntity;

public interface JpaCartItemRepository extends JpaRepository<CartItemEntity, UUID> {
    void deleteByCartId(UUID cartId);

    void deleteByProductId(UUID productId);
}
