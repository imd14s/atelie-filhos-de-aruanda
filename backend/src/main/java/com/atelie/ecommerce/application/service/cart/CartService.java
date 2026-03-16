package com.atelie.ecommerce.application.service.cart;

import com.atelie.ecommerce.api.common.exception.BusinessException;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.cart.CartEntity;
import com.atelie.ecommerce.infrastructure.persistence.cart.CartItemEntity;
import com.atelie.ecommerce.infrastructure.persistence.cart.JpaCartRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.atelie.ecommerce.application.service.analytics.AnalyticsService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CartService {

    private final JpaCartRepository cartRepository;
    private final AnalyticsService analyticsService;
    private final JpaProductRepository productRepository;
    private final JpaProductVariantRepository variantRepository;
    private final JpaUserRepository userRepository;

    @Transactional
    public CartEntity getCartByUserId(UUID userId) {
        return cartRepository.findByUserId(userId)
                .orElseGet(() -> {
                    UserEntity user = userRepository.findById(userId)
                            .orElseThrow(() -> new BusinessException("Usuário não encontrado: " + userId));
                    CartEntity newCart = CartEntity.builder()
                            .user(user)
                            .build();
                    return cartRepository.save(newCart);
                });
    }

    @Transactional
    public CartEntity syncCart(UUID userId, List<Map<String, Object>> items) {
        CartEntity cart = getCartByUserId(userId);

        // Limpa itens atuais
        cart.getItems().clear();

        for (Map<String, Object> itemData : items) {
            UUID productId = UUID.fromString((String) itemData.get("id"));
            Object variantIdObj = itemData.get("variantId");
            UUID variantId = (variantIdObj != null && !variantIdObj.toString().isBlank())
                    ? UUID.fromString(variantIdObj.toString())
                    : null;
            Integer quantity = (Integer) itemData.get("quantity");

            ProductEntity product = productRepository.findById(productId)
                    .orElseThrow(() -> new BusinessException("Produto não encontrado: " + productId));
            
            ProductVariantEntity variant = null;
            if (variantId != null) {
                variant = variantRepository.findById(variantId).orElse(null);
            }

            CartItemEntity item = CartItemEntity.builder()
                    .cart(cart)
                    .product(product)
                    .variant(variant)
                    .quantity(quantity)
                    .addedAt(LocalDateTime.now())
                    .build();

            cart.getItems().add(item);
        }

        // Registrar evento de analytics para o funil
        try {
            items.forEach(item -> {
                UUID productId = item.get("id") != null ? UUID.fromString(item.get("id").toString()) : null;
                if (productId != null) {
                    analyticsService.recordEvent(new com.atelie.ecommerce.api.analytics.dto.AnalyticsEventRequest(
                            "CART_ADD",
                            productId,
                            userId,
                            null, null, null, null, null, null,
                            Map.of("quantity", item.get("quantity") != null ? item.get("quantity") : 1)
                    ));
                }
            });
        } catch (Exception e) {
            log.warn("Falha ao registrar evento de analytics no syncCart: {}", e.getMessage());
        }

        return cartRepository.save(cart);
    }

    @Transactional
    public void clearCart(UUID userId) {
        cartRepository.findByUserId(userId).ifPresent(cart -> {
            cart.getItems().clear();
            cartRepository.save(cart);
        });
    }
}
