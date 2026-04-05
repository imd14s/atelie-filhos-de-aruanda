package com.atelie.ecommerce.application.service.cart;

import com.atelie.ecommerce.domain.cart.dto.CartSyncRequest;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.cart.gateway.CartGateway;
import com.atelie.ecommerce.domain.cart.model.Cart;
import com.atelie.ecommerce.domain.cart.model.CartItem;
import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.domain.catalog.gateway.ProductVariantGateway;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Serviço responsável pela gestão do carrinho de compras.
 * Segue os princípios de Clean Architecture, operando com modelos de Domínio e Gateways.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CartService {

    private final CartGateway cartGateway;
    private final ProductGateway productGateway;
    private final ProductVariantGateway variantGateway;
    private final UserRepository userRepository;

    /**
     * Obtém o carrinho do usuário. Se não existir, cria um novo.
     * @return Modelo de Domínio Cart
     */
    @Transactional
    public Cart getCartByUserId(UUID userId) {
        log.info("Buscando carrinho para o usuário: {}", userId);
        return cartGateway.findByUserId(userId)
                .orElseGet(() -> createNewCart(userId));
    }

    private static final int MAX_QUANTITY_PER_ITEM = 99;
    private static final int MIN_QUANTITY = 1;

    /**
     * Sincroniza os itens do carrinho com a lista fornecida.
     * Valida limites de quantidade: mínimo 1, máximo 99 por item.
     * @return Modelo de Domínio Cart atualizado
     */
    @Transactional
    public Cart syncCart(CartSyncRequest request) {
        log.info("Sincronizando carrinho para usuário: {}. Itens recebidos: {}", request.userId(), request.items().size());
        
        Cart cart = cartGateway.findByUserId(request.userId())
                .orElseGet(() -> createNewCart(request.userId()));

        List<CartItem> domainItems = request.items().stream()
                .filter(item -> item.id() != null)
                .map(itemDto -> {
                    int quantity = itemDto.quantity() != null ? itemDto.quantity() : 1;
                    
                    if (quantity < MIN_QUANTITY) {
                        throw new BusinessException("Quantidade inválida: deve ser maior que zero");
                    }
                    if (quantity > MAX_QUANTITY_PER_ITEM) {
                        throw new BusinessException("Quantidade máxima excedida: máximo " + MAX_QUANTITY_PER_ITEM + " unidades por item");
                    }
                    
                    Product product = productGateway.findById(itemDto.id())
                            .orElseThrow(() -> new BusinessException("Produto não encontrado ID: " + itemDto.id()));
                    
                    ProductVariant variant = null;
                    if (itemDto.variantId() != null) {
                        variant = variantGateway.findById(itemDto.variantId())
                                .orElseThrow(() -> new BusinessException("Variante não encontrada ID: " + itemDto.variantId()));
                    }

                    return CartItem.builder()
                            .productId(product.getId())
                            .variantId(variant != null ? variant.getId() : null)
                            .productName(product.getName())
                            .quantity(quantity)
                            .price(variant != null ? variant.getPrice() : product.getPrice())
                            .addedAt(LocalDateTime.now())
                            .build();
                })
                .collect(Collectors.toList());

        cart.setItems(domainItems);
        cart.setUpdatedAt(LocalDateTime.now());

        return cartGateway.save(cart);
    }

    private Cart createNewCart(UUID userId) {
        log.info("Iniciando criação de novo carrinho para usuário: {}", userId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("Usuário inexistente para criação de carrinho: " + userId));
        
        Cart newCart = Cart.builder()
                .userId(user.getId())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        return cartGateway.save(newCart);
    }

    /**
     * Remove todos os itens do carrinho.
     */
    @Transactional
    public void clearCart(UUID userId) {
        log.info("Limpando carrinho do usuário: {}", userId);
        cartGateway.findByUserId(userId).ifPresent(cart -> {
            cart.getItems().clear();
            cart.setUpdatedAt(LocalDateTime.now());
            cartGateway.save(cart);
        });
    }
}
