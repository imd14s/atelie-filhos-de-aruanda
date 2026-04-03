package com.atelie.ecommerce.api.catalog.review;

import com.atelie.ecommerce.api.catalog.dto.ReviewResponse;
import com.atelie.ecommerce.application.service.review.ReviewService;
import com.atelie.ecommerce.application.service.review.ReviewService.PendingReviewProduct;
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.Review;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.atelie.ecommerce.application.security.UserPrincipal;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;
    private final ProductService productService;

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ReviewResponse> create(@RequestBody ReviewCreateRequest request, Authentication authentication) {
        String userId = getAuthenticatedUserId(authentication);

        Review review = reviewService.createReview(
                userId,
                request.productId().toString(),
                request.orderId() != null ? request.orderId().toString() : null,
                request.rating(),
                request.comment(),
                request.media());
        return ResponseEntity.ok(toResponse(review));
    }

    @GetMapping("/product/{productId}")
    public ResponseEntity<List<ReviewResponse>> getByProduct(@PathVariable String productId) {
        return ResponseEntity.ok(reviewService.getProductReviews(productId).stream()
                .map(this::toResponse).collect(Collectors.toList()));
    }

    @GetMapping("/my")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<ReviewResponse>> getMyReviews(Authentication authentication) {
        String userId = getAuthenticatedUserId(authentication);
        return ResponseEntity.ok(reviewService.getUserReviews(userId).stream()
                .map(this::toResponse).collect(Collectors.toList()));
    }

    @GetMapping("/my/pending")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<PendingReviewProduct>> getMyPending(Authentication authentication) {
        String userId = getAuthenticatedUserId(authentication);
        return ResponseEntity.ok(reviewService.getPendingReviews(userId));
    }

    private ReviewResponse toResponse(Review review) {
        String productName = null;
        String productImage = null;

        try {
            if (review.getProductId() != null) {
                Product product = productService.findById(UUID.fromString(review.getProductId()));
                if (product != null) {
                    productName = product.getName();
                    productImage = product.getMedia() != null && !product.getMedia().isEmpty() 
                        ? product.getMedia().stream()
                            .filter(m -> !"VIDEO".equals(m.getType()))
                            .map(com.atelie.ecommerce.domain.catalog.model.ProductMedia::getUrl)
                            .findFirst().orElse(null) : null;
                }
            }
        } catch (Exception e) {
            // Log error or ignore if product not found
        }

        return ReviewResponse.builder()
                .id(review.getId())
                .productId(review.getProductId())
                .orderId(review.getOrderId())
                .userId(review.getUserId())
                .userName(review.getUserName())
                .productName(productName)
                .productImage(productImage)
                .rating(review.getRating())
                .comment(review.getComment())
                .mediaUrls(review.getMediaUrls())
                .createdAt(review.getCreatedAt())
                .approved(review.isApproved())
                .reply(review.getReply())
                .userPhotoUrl(review.getUserPhotoUrl())
                .build();
    }
    
    private String getAuthenticatedUserId(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not authenticated");
        }
        return principal.getId();
    }

    public record ReviewCreateRequest(
            UUID productId,
            UUID orderId,
            Integer rating,
            String comment,
            List<Map<String, String>> media) {
    }
}
