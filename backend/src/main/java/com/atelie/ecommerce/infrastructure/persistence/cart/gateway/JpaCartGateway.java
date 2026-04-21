package com.atelie.ecommerce.infrastructure.persistence.cart.gateway;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.cart.gateway.CartGateway;
import com.atelie.ecommerce.domain.cart.model.Cart;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.cart.CartEntity;
import com.atelie.ecommerce.infrastructure.persistence.cart.CartItemEntity;
import com.atelie.ecommerce.infrastructure.persistence.cart.JpaCartRepository;
import com.atelie.ecommerce.infrastructure.persistence.cart.mapper.CartPersistenceMapper;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;

@Component
@RequiredArgsConstructor
public class JpaCartGateway implements CartGateway {

    private final JpaCartRepository cartRepository;
    private final JpaUserRepository userRepository;
    private final JpaProductVariantRepository variantRepository;
    private final CartPersistenceMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public Optional<Cart> findByUserId(UUID userId) {
        return cartRepository.findByUserId(userId).map(mapper::toDomain);
    }

    @Override
    @Transactional
    public Cart save(Cart cart) {
        UserEntity user = userRepository.findById(cart.getUserId())
                .orElseThrow(() -> new IllegalArgumentException("Usuário não encontrado: " + cart.getUserId()));

        CartEntity entity = cartRepository.findByUserId(cart.getUserId())
                .orElseGet(() -> CartEntity.builder().user(user).build());

        // Atualizar campos básicos
        entity.setUpdatedAt(java.time.LocalDateTime.now());

        // Sincronizar itens
        entity.getItems().clear();
        entity.getItems().addAll(cart.getItems().stream()
                .map(item -> {
                    ProductVariantEntity variant = variantRepository.findById(item.getVariantId())
                            .orElseThrow(() -> new IllegalArgumentException("Variante não encontrada: " + item.getVariantId()));
                    
                    return CartItemEntity.builder()
                            .cart(entity)
                            .product(variant.getProduct())
                            .variant(variant)
                            .quantity(item.getQuantity())
                            .build();
                })
                .collect(Collectors.toList()));

        CartEntity saved = cartRepository.save(entity);
        return mapper.toDomain(saved);
    }

    @Override
    @Transactional
    public void deleteByUserId(UUID userId) {
        cartRepository.deleteByUserId(userId);
    }
}
