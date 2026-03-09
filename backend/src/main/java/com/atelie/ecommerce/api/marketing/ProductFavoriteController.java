package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.api.marketing.dto.FavoriteRankingDTO;
import com.atelie.ecommerce.api.marketing.dto.FavoriteResponseDTO;
import com.atelie.ecommerce.infrastructure.persistence.marketing.ProductFavoriteRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.ProductFavoriteEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.UserRepository;
import com.atelie.ecommerce.infrastructure.security.UserPrincipal;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/favorites")
public class ProductFavoriteController {

    private final ProductFavoriteRepository favoriteRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public ProductFavoriteController(ProductFavoriteRepository favoriteRepository,
            ProductRepository productRepository,
            UserRepository userRepository) {
        this.favoriteRepository = favoriteRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    private void validateOwnership(UUID userId, Authentication authentication) {
        boolean isAdmin = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        
        if (!isAdmin) {
            if (authentication == null) {
                throw new AccessDeniedException("Autenticação necessária.");
            }
            UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
            if (!userId.toString().equals(principal.getId())) {
                throw new AccessDeniedException("Você não tem permissão para esta ação.");
            }
        }
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<FavoriteResponseDTO>> getMyFavorites(@PathVariable UUID userId, Authentication authentication) {
        validateOwnership(userId, authentication);
        
        List<FavoriteResponseDTO> favorites = favoriteRepository.findByUserId(userId).stream()
                .map(this::toResponseDTO)
                .collect(Collectors.toList());
                
        return ResponseEntity.ok(favorites);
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
