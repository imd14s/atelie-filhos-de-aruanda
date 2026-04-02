package com.atelie.ecommerce.api.cart;

import com.atelie.ecommerce.api.cart.dto.CartItemSyncRequestDTO;
import com.atelie.ecommerce.api.cart.dto.CartResponseDTO;
import com.atelie.ecommerce.api.cart.mapper.CartMapper;
import com.atelie.ecommerce.application.service.cart.CartService;
import com.atelie.ecommerce.domain.cart.model.Cart;
import com.atelie.ecommerce.infrastructure.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;
    private final CartMapper cartMapper;

    private UUID getAuthenticatedUserId(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal)) {
            throw new com.atelie.ecommerce.api.common.exception.UnauthorizedException("Usuário não autenticado.");
        }
        return UUID.fromString(((UserPrincipal) authentication.getPrincipal()).getId());
    }

    @GetMapping
    public ResponseEntity<CartResponseDTO> getCart(Authentication authentication) {
        UUID userId = getAuthenticatedUserId(authentication);
        Cart cart = cartService.getCartByUserId(userId);
        return ResponseEntity.ok(cartMapper.toResponse(cart));
    }

    @PutMapping
    public ResponseEntity<CartResponseDTO> syncCart(
            @RequestBody List<CartItemSyncRequestDTO> items, 
            Authentication authentication) {
        UUID userId = getAuthenticatedUserId(authentication);
        Cart cart = cartService.syncCart(userId, items);
        return ResponseEntity.ok(cartMapper.toResponse(cart));
    }

    @DeleteMapping
    public ResponseEntity<Void> clearCart(Authentication authentication) {
        UUID userId = getAuthenticatedUserId(authentication);
        cartService.clearCart(userId);
        return ResponseEntity.noContent().build();
    }
}
