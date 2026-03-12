package com.atelie.ecommerce.domain.cart.repository;

import com.atelie.ecommerce.domain.cart.model.Cart;
import java.util.Optional;
import java.util.UUID;

public interface CartRepository {
    Optional<Cart> findByUserId(UUID userId);
    Cart save(Cart cart);
    void deleteByUserId(UUID userId);
}
