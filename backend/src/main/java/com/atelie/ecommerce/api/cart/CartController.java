package com.atelie.ecommerce.api.cart;

import com.atelie.ecommerce.application.service.cart.CartService;
import com.atelie.ecommerce.infrastructure.persistence.cart.CartEntity;
import com.atelie.ecommerce.api.common.exception.ForbiddenException;
import com.atelie.ecommerce.infrastructure.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.transaction.annotation.Transactional;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CartController {

    private final CartService cartService;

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
    public ResponseEntity<Map<String, Object>> getCart(@PathVariable UUID userId, Authentication authentication) {
        validateOwnership(userId, authentication);
        CartEntity cart = cartService.getCartByUserId(userId);
        return ResponseEntity.ok(mapCartToResponse(cart));
    }

    @PostMapping("/{userId}/sync")
    public ResponseEntity<Map<String, Object>> syncCart(
            @PathVariable UUID userId,
            @RequestBody List<Map<String, Object>> items, Authentication authentication) {
        validateOwnership(userId, authentication);
        CartEntity cart = cartService.syncCart(userId, items);
        return ResponseEntity.ok(mapCartToResponse(cart));
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> clearCart(@PathVariable UUID userId, Authentication authentication) {
        validateOwnership(userId, authentication);
        cartService.clearCart(userId);
        return ResponseEntity.noContent().build();
    }

    private Map<String, Object> mapCartToResponse(CartEntity cart) {
        return Map.of(
                "id", cart.getId(),
                "items", cart.getItems().stream().map(item -> {
                    // Prioriza imagem da variante (filtrando vídeos); fallback para imagem do produto
                    String variantImage = (item.getVariant() != null && item.getVariant().getImages() != null && !item.getVariant().getImages().isEmpty())
                            ? item.getVariant().getImages().stream()
                                    .filter(url -> !com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity.isVideoUrl(url))
                                    .findFirst()
                                    .orElse(item.getVariant().getImages().stream().findFirst().orElse(null))
                            : (item.getVariant() != null && item.getVariant().getImageUrl() != null)
                                ? item.getVariant().getImageUrl()
                                : null;
                    String finalImage = variantImage != null ? variantImage
                            : (item.getProduct().getImageUrl() != null ? item.getProduct().getImageUrl() : "");

                    java.util.Map<String, Object> itemMap = new java.util.HashMap<>();
                    itemMap.put("id", item.getProduct().getId());
                    itemMap.put("name", item.getProduct().getName() != null ? item.getProduct().getName() : "Produto sem nome");
                    itemMap.put("price", item.getProduct().getPrice() != null ? item.getProduct().getPrice() : java.math.BigDecimal.ZERO);
                    itemMap.put("images", finalImage.isEmpty() ? List.of() : List.of(finalImage));
                    itemMap.put("quantity", item.getQuantity() != null ? item.getQuantity() : 0);
                    itemMap.put("variantId", item.getVariant() != null ? item.getVariant().getId().toString() : "");
                    return itemMap;
                }).collect(Collectors.toList()));
    }
}
