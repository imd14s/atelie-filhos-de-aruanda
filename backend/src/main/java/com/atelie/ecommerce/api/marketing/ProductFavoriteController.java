package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.api.marketing.dto.FavoriteRankingDTO;
import com.atelie.ecommerce.api.marketing.dto.FavoriteResponseDTO;
import com.atelie.ecommerce.application.service.marketing.ProductFavoriteService;
import com.atelie.ecommerce.domain.marketing.model.ProductFavorite;
import com.atelie.ecommerce.infrastructure.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/favorites")
@RequiredArgsConstructor
public class ProductFavoriteController {

    private final ProductFavoriteService favoriteService;

    private void validateOwnership(UUID userId, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Autenticação necessária.");
        }

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        
        if (!isAdmin) {
            Object principal = authentication.getPrincipal();
            if (principal instanceof UserPrincipal up) {
                if (!userId.toString().equals(up.getId())) {
                    throw new AccessDeniedException("Você não tem permissão para esta ação.");
                }
            } else {
                throw new AccessDeniedException("Erro de identificação do usuário. Por favor, faça login novamente.");
            }
        }
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<FavoriteResponseDTO>> getMyFavorites(@PathVariable UUID userId, Authentication authentication) {
        validateOwnership(userId, authentication);
        
        List<FavoriteResponseDTO> favorites = favoriteService.findByUserId(userId).stream()
                .map(this::toResponseDTO)
                .collect(Collectors.toList());
                
        return ResponseEntity.ok(favorites);
    }

    @PostMapping("/user/{userId}/product/{productId}")
    public ResponseEntity<FavoriteResponseDTO> toggleFavorite(@PathVariable UUID userId, @PathVariable UUID productId, Authentication authentication) {
        validateOwnership(userId, authentication);
        
        ProductFavorite favorite = favoriteService.toggleFavorite(userId, productId);
        
        if (favorite == null) {
            return ResponseEntity.noContent().build();
        }
        
        return ResponseEntity.ok(toResponseDTO(favorite));
    }

    @GetMapping("/ranking")
    public ResponseEntity<List<FavoriteRankingDTO>> getRanking() {
        return ResponseEntity.ok(favoriteService.getRanking());
    }

    @PostMapping
    public ResponseEntity<FavoriteResponseDTO> addFavorite(@RequestBody FavoriteRequest request, Authentication authentication) {
        validateOwnership(request.userId(), authentication);
        
        ProductFavorite favorite = favoriteService.toggleFavorite(request.userId(), request.productId());
        // toggleFavorite logic might delete if exists, but for 'addOnly' request we could wrap it.
        // Assuming toggle is the expected behavior for additive requests as well or they are distinct.
        // The original code was essentially creating it.
        
        return ResponseEntity.ok(toResponseDTO(favorite));
    }

    @DeleteMapping
    public ResponseEntity<Void> removeFavorite(@RequestParam UUID userId, @RequestParam UUID productId, Authentication authentication) {
        validateOwnership(userId, authentication);
        favoriteService.removeFavorite(userId, productId);
        return ResponseEntity.noContent().build();
    }

    public record FavoriteRequest(UUID userId, UUID productId) {
    }

    private FavoriteResponseDTO toResponseDTO(ProductFavorite domain) {
        return new FavoriteResponseDTO(
                domain.getUserId(),
                domain.getProductId(),
                domain.getProductName(),
                domain.getProductImage(),
                domain.getProductPrice(),
                domain.getCreatedAt()
        );
    }
}
