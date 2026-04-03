package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.api.marketing.dto.FavoriteRankingDTO;
import com.atelie.ecommerce.api.marketing.dto.FavoriteResponseDTO;
import com.atelie.ecommerce.application.service.marketing.ProductFavoriteService;
import com.atelie.ecommerce.domain.marketing.model.ProductFavorite;
import com.atelie.ecommerce.application.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.transaction.annotation.Transactional;
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.api.catalog.product.mapper.ProductResponseMapper;
import com.atelie.ecommerce.api.marketing.mapper.ProductFavoriteMapper;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/favorites")
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductFavoriteController {

    private final ProductFavoriteService favoriteService;
    private final ProductResponseMapper productMapper;
    private final ProductService productService;
    private final ProductFavoriteMapper favoriteMapper;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<FavoriteResponseDTO>> getMyFavorites(Authentication authentication) {
        UUID userId = getAuthenticatedUserId(authentication);
        
        List<FavoriteResponseDTO> favorites = favoriteService.findEntitiesByUserId(userId).stream()
                .map(entity -> {
                    var dto = favoriteMapper.toResponseDTO(entity);
                    var productDomain = productService.findById(entity.getProduct().getId());
                    return new FavoriteResponseDTO(
                        dto.userId(),
                        dto.productId(),
                        dto.productName(),
                        dto.productImage(),
                        dto.productPrice(),
                        productMapper.toResponse(productDomain),
                        dto.createdAt()
                    );
                })
                .collect(Collectors.toList());
                
        return ResponseEntity.ok(favorites);
    }
 
    @GetMapping("/ranking")
    public ResponseEntity<List<FavoriteRankingDTO>> getRanking() {
        return ResponseEntity.ok(favoriteService.getRanking());
    }
 
    @PostMapping
    @Transactional
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<FavoriteResponseDTO> addFavorite(@RequestBody FavoriteRequest request, Authentication authentication) {
        UUID userId = getAuthenticatedUserId(authentication);
        
        ProductFavorite favorite = favoriteService.toggleFavorite(userId, request.productId());
        if (favorite == null) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(favoriteMapper.toResponseDTO(favorite));
    }
 
    @DeleteMapping("/{productId}")
    @Transactional
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> removeFavorite(@PathVariable UUID productId, Authentication authentication) {
        UUID userId = getAuthenticatedUserId(authentication);
        favoriteService.removeFavorite(userId, productId);
        return ResponseEntity.noContent().build();
    }
 
    private UUID getAuthenticatedUserId(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuário não autenticado.");
        }
        return UUID.fromString(principal.getId());
    }
 
    public record FavoriteRequest(UUID productId) {
    }

}
