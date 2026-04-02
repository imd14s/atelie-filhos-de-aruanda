package com.atelie.ecommerce.api.cart;

import com.atelie.ecommerce.api.cart.dto.CartItemSyncRequestDTO;
import com.atelie.ecommerce.api.cart.dto.CartResponseDTO;
import com.atelie.ecommerce.api.cart.mapper.CartMapper;
import com.atelie.ecommerce.application.service.cart.CartService;
import com.atelie.ecommerce.domain.cart.model.Cart;
import com.atelie.ecommerce.api.common.exception.ForbiddenException;
import com.atelie.ecommerce.infrastructure.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;
    private final CartMapper cartMapper;

    private void validateOwnership(UUID userId, Authentication authentication) {
        boolean isAdmin = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        
        if (!isAdmin) {
            if (authentication == null) {
                throw new ForbiddenException("Autenticação necessária.");
            }
            UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
            if (!userId.toString().equals(principal.getId())) {
                throw new ForbiddenException("Você não tem permissão para esta ação.");
            }
        }
    }

    @GetMapping("/{userId}")
    public ResponseEntity<CartResponseDTO> getCart(@PathVariable UUID userId, Authentication authentication) {
        validateOwnership(userId, authentication);
        Cart cart = cartService.getCartByUserId(userId);
        return ResponseEntity.ok(cartMapper.toResponse(cart));
    }

    @PostMapping("/{userId}/sync")
    public ResponseEntity<CartResponseDTO> syncCart(
            @PathVariable UUID userId,
            @RequestBody List<CartItemSyncRequestDTO> items, Authentication authentication) {
        validateOwnership(userId, authentication);
        Cart cart = cartService.syncCart(userId, items);
        return ResponseEntity.ok(cartMapper.toResponse(cart));
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> clearCart(@PathVariable UUID userId, Authentication authentication) {
        validateOwnership(userId, authentication);
        cartService.clearCart(userId);
        return ResponseEntity.noContent().build();
    }
}
