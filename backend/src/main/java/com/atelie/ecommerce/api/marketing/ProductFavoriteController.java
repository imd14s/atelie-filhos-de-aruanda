package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.api.marketing.dto.FavoriteRankingDTO;
import com.atelie.ecommerce.api.marketing.dto.FavoriteResponseDTO;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductFavoriteRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.ProductFavoriteEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.security.UserPrincipal;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/favorites")
@Transactional
public class ProductFavoriteController {

    private final JpaProductFavoriteRepository favoriteRepository;
    private final JpaProductRepository productRepository;
    private final JpaUserRepository userRepository;

    public ProductFavoriteController(JpaProductFavoriteRepository favoriteRepository,
            JpaProductRepository productRepository,
            JpaUserRepository userRepository) {
        this.favoriteRepository = favoriteRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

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
                // Se por algum motivo não for UserPrincipal (ex: fallback genérico), 
                // comparamos pelo username (email) se o userId for compatível ou 
                // simplesmente negamos por segurança se o ID não puder ser verificado.
                throw new AccessDeniedException("Erro de identificação do usuário. Por favor, faça login novamente.");
            }
        }
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<FavoriteResponseDTO>> getMyFavorites(@PathVariable UUID userId, Authentication authentication) {
        validateOwnership(userId, authentication);
        
        List<FavoriteResponseDTO> favorites = favoriteRepository.findDistinctByUserId(userId).stream()
                .map(this::toResponseDTO)
                .collect(Collectors.toList());
                
        return ResponseEntity.ok(favorites);
    }

    @PostMapping("/user/{userId}/product/{productId}")
    public ResponseEntity<FavoriteResponseDTO> toggleFavorite(@PathVariable UUID userId, @PathVariable UUID productId, Authentication authentication) {
        validateOwnership(userId, authentication);
        
        var id = new ProductFavoriteEntity.FavoriteId(userId, productId);
        var existing = favoriteRepository.findById(id);
        
        if (existing.isPresent()) {
            favoriteRepository.deleteById(id);
            return ResponseEntity.noContent().build();
        } else {
            var product = productRepository.findById(productId)
                    .orElseThrow(() -> new com.atelie.ecommerce.api.common.exception.NotFoundException("Product not found"));
            var user = userRepository.findById(userId)
                    .orElseThrow(() -> new com.atelie.ecommerce.api.common.exception.NotFoundException("User not found"));

            var favorite = ProductFavoriteEntity.builder()
                    .id(id)
                    .product(product)
                    .user(user)
                    .build();

            favorite = favoriteRepository.save(favorite);
            return ResponseEntity.ok(toResponseDTO(favorite));
        }
    }

    @GetMapping("/ranking")
    public ResponseEntity<List<FavoriteRankingDTO>> getRanking() {
        List<FavoriteRankingDTO> ranking = favoriteRepository.findFavoriteRanking();

        List<FavoriteRankingDTO> enhancedRanking = ranking.stream().map(dto -> {
            if (dto.productImage() == null || dto.productImage().isBlank()) {
                return productRepository.findById(dto.productId())
                        .map(p -> new FavoriteRankingDTO(
                                dto.productId(),
                                dto.productName(),
                                (p.getImages() != null && !p.getImages().isEmpty()) ? p.getFirstImageUrl() : null,
                                dto.productPrice(),
                                dto.favCount()))
                        .orElse(dto);
            }
            return dto;
        }).toList();

        return ResponseEntity.ok(enhancedRanking);
    }

    @PostMapping
    public ResponseEntity<FavoriteResponseDTO> addFavorite(@RequestBody FavoriteRequest request, Authentication authentication) {
        validateOwnership(request.userId(), authentication);
        
        var product = productRepository.findById(request.productId())
                .orElseThrow(() -> new RuntimeException("Product not found"));
        var user = userRepository.findById(request.userId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        var favorite = ProductFavoriteEntity.builder()
                .id(new ProductFavoriteEntity.FavoriteId(request.userId(), request.productId()))
                .product(product)
                .user(user)
                .build();

        favorite = favoriteRepository.save(favorite);
        return ResponseEntity.ok(toResponseDTO(favorite));
    }

    @DeleteMapping
    public ResponseEntity<Void> removeFavorite(@RequestParam UUID userId, @RequestParam UUID productId, Authentication authentication) {
        validateOwnership(userId, authentication);
        favoriteRepository.deleteById(new ProductFavoriteEntity.FavoriteId(userId, productId));
        return ResponseEntity.noContent().build();
    }

    public record FavoriteRequest(UUID userId, UUID productId) {
    }

    private FavoriteResponseDTO toResponseDTO(ProductFavoriteEntity entity) {
        String productImage = null;
        if (entity.getProduct().getImages() != null && !entity.getProduct().getImages().isEmpty()) {
            productImage = entity.getProduct().getFirstImageUrl();
        }

        return new FavoriteResponseDTO(
                entity.getUser().getId(),
                entity.getProduct().getId(),
                entity.getProduct().getName(),
                productImage,
                entity.getProduct().getPrice(),
                entity.getCreatedAt()
        );
    }
}
