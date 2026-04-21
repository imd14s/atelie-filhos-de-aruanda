package com.atelie.ecommerce.api.cart;

import java.util.ArrayList;
import java.util.UUID;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.api.cart.mapper.CartMapper;
import com.atelie.ecommerce.application.dto.cart.CartResponseDTO;
import com.atelie.ecommerce.application.dto.cart.CartSyncRequest;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.cart.CartService;
import com.atelie.ecommerce.domain.cart.dto.CartSyncRequest;
import com.atelie.ecommerce.domain.cart.model.Cart;






/**
 * Controller para gestão do carrinho do usuário autenticado.
 * Todos os endpoints requerem autenticação via @PreAuthorize.
 */
@Slf4j
@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class CartController {

    private final CartService cartService;
    private final CartMapper cartMapper;


    @GetMapping
    public ResponseEntity<CartResponseDTO> getCart(@AuthenticationPrincipal UserPrincipal principal) {
        UUID userId = UUID.fromString(principal.getId());
        Cart cart = cartService.getCartByUserId(userId);
        return ResponseEntity.ok(cartMapper.toResponse(cart));
    }

    @PutMapping
    public ResponseEntity<CartResponseDTO> syncCart(
            @Valid @RequestBody CartSyncRequest request, 
            @AuthenticationPrincipal UserPrincipal principal) {
        UUID userId = UUID.fromString(principal.getId());
        
        var cartItems = new java.util.ArrayList<com.atelie.ecommerce.domain.cart.dto.CartSyncRequest.CartItem>();
        if (request.items() != null) {
            for (var item : request.items()) {
                cartItems.add(new com.atelie.ecommerce.domain.cart.dto.CartSyncRequest.CartItem(
                    item.id(), item.variantId(), item.quantity()));
            }
        }
        
        var domainRequest = com.atelie.ecommerce.domain.cart.dto.CartSyncRequest.create(userId, cartItems);
        Cart cart = cartService.syncCart(domainRequest);
        return ResponseEntity.ok(cartMapper.toResponse(cart));
    }

    @DeleteMapping
    public ResponseEntity<Void> clearCart(@AuthenticationPrincipal UserPrincipal principal) {
        UUID userId = UUID.fromString(principal.getId());
        cartService.clearCart(userId);
        return ResponseEntity.noContent().build();
    }
}
