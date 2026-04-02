package com.atelie.ecommerce.application.service.cart;

import com.atelie.ecommerce.api.cart.dto.CartItemSyncRequestDTO;
import com.atelie.ecommerce.api.common.exception.BusinessException;
import com.atelie.ecommerce.domain.cart.model.Cart;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.cart.CartEntity;
import com.atelie.ecommerce.infrastructure.persistence.cart.CartItemEntity;
import com.atelie.ecommerce.infrastructure.persistence.cart.JpaCartRepository;
import com.atelie.ecommerce.infrastructure.persistence.cart.mapper.CartPersistenceMapper;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável pela gestão do carrinho de compras.
 * Segue os princípios de Clean Architecture, operando com modelos de Domínio.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CartService {

    private final JpaCartRepository cartRepository;
    private final JpaProductRepository productRepository;
    private final JpaProductVariantRepository variantRepository;
    private final JpaUserRepository userRepository;
    private final CartPersistenceMapper persistenceMapper;

    /**
     * Obtém o carrinho do usuário. Se não existir, cria um novo.
     * @return Modelo de Domínio Cart
     */
    @Transactional
    public Cart getCartByUserId(UUID userId) {
        log.info("Buscando carrinho para o usuário: {}", userId);
        CartEntity entity = cartRepository.findByUserId(userId)
                .orElseGet(() -> createCartEntity(userId));
        return persistenceMapper.toDomain(entity);
    }

    /**
     * Sincroniza os itens do carrinho com a lista fornecida.
     * @return Modelo de Domínio Cart atualizado
     */
    @Transactional
    public Cart syncCart(UUID userId, List<CartItemSyncRequestDTO> items) {
        log.info("Sincronizando carrinho para usuário: {}. Itens recebidos: {}", userId, items.size());
        
        CartEntity cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> createCartEntity(userId));

        // Limpeza atômica para garantir consistência
        cart.getItems().clear();

        for (CartItemSyncRequestDTO itemDto : items) {
            processItemSync(cart, itemDto);
        }

        CartEntity saved = cartRepository.save(cart);
        return persistenceMapper.toDomain(saved);
    }

    private void processItemSync(CartEntity cart, CartItemSyncRequestDTO itemDto) {
        if (itemDto.id() == null) return;

        ProductEntity product = productRepository.findById(itemDto.id())
                .orElseThrow(() -> new BusinessException("Produto não encontrado ID: " + itemDto.id()));
        
        ProductVariantEntity variant = null;
        if (itemDto.variantId() != null) {
            variant = variantRepository.findById(itemDto.variantId())
                    .orElseThrow(() -> new BusinessException("Variante não encontrada ID: " + itemDto.variantId()));
        }

        CartItemEntity item = CartItemEntity.builder()
                .cart(cart)
                .product(product)
                .variant(variant)
                .quantity(itemDto.quantity() != null ? itemDto.quantity() : 1)
                .addedAt(LocalDateTime.now())
                .build();

        cart.getItems().add(item);
    }

    private CartEntity createCartEntity(UUID userId) {
        log.info("Iniciando criação de novo carrinho para usuário: {}", userId);
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("Usuário inexistente para criação de carrinho: " + userId));
        
        CartEntity newCart = CartEntity.builder()
                .user(user)
                .build();
        return cartRepository.save(newCart);
    }

    /**
     * Remove todos os itens do carrinho.
     */
    @Transactional
    public void clearCart(UUID userId) {
        log.info("Limpando carrinho do usuário: {}", userId);
        cartRepository.findByUserId(userId).ifPresent(cart -> {
            cart.getItems().clear();
            cartRepository.save(cart);
        });
    }
}
