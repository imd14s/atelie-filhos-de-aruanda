package com.atelie.ecommerce.api.marketing;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import com.atelie.ecommerce.application.dto.marketing.FavoriteRankingDTO;
import com.atelie.ecommerce.application.dto.marketing.FavoriteRequest;
import com.atelie.ecommerce.application.dto.marketing.FavoriteResponseDTO;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.marketing.ProductFavoriteService;
import com.atelie.ecommerce.domain.marketing.model.ProductFavorite;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;


 
 
 
/**
 * Controller para gestão de produtos favoritos (CP-1.5).
 */
@RestController
@RequestMapping("/api/favorites")
@RequiredArgsConstructor
public class ProductFavoriteController {
 
    private final ProductFavoriteService favoriteService;
 
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<FavoriteResponseDTO>> getMyFavorites(@AuthenticationPrincipal UserPrincipal principal) {
        UUID userId = UUID.fromString(principal.getId());
        
        List<FavoriteResponseDTO> favorites = favoriteService.findByUserId(userId).stream()
                .map(this::toResponseDTO)
                .collect(Collectors.toList());
                
        return ResponseEntity.ok(favorites);
    }
 
    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<FavoriteResponseDTO> toggleFavorite(
            @Valid @RequestBody FavoriteRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        
        UUID userId = UUID.fromString(principal.getId());
        ProductFavorite result = favoriteService.toggleFavorite(userId, request.productId(), request.variantId());
        
        if (result == null) {
            return ResponseEntity.noContent().build();
        }
        
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponseDTO(result));
    }
 
    @DeleteMapping("/{productId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> removeFavorite(
            @PathVariable UUID productId,
            @RequestParam(required = false) UUID variantId,
            @AuthenticationPrincipal UserPrincipal principal) {
        
        UUID userId = UUID.fromString(principal.getId());
        favoriteService.removeFavorite(userId, productId, variantId);
        return ResponseEntity.noContent().build();
    }
 
	@GetMapping("/ranking")
	public ResponseEntity<List<FavoriteRankingDTO>> getRanking() {
		return ResponseEntity.ok(favoriteService.getRankingDTO());
	}

	private FavoriteResponseDTO toResponseDTO(ProductFavorite domain) {
		if (domain == null) return null;
		return new FavoriteResponseDTO(
			domain.getUserId(),
			domain.getProductId(),
			domain.getVariantId(),
			domain.getProductName(),
			domain.getProductImage(),
			domain.getProductPrice(),
			null,
			domain.getCreatedAt()
		);
	}
}
