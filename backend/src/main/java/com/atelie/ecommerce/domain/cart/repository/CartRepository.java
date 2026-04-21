package com.atelie.ecommerce.domain.cart.repository;

import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.cart.model.Cart;

public interface CartRepository {
    Optional<Cart> findByUserId(UUID userId);
    Cart save(Cart cart);
    void deleteByUserId(UUID userId);
}
