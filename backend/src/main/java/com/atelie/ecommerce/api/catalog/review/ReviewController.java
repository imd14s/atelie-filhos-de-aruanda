package com.atelie.ecommerce.api.catalog.review;

import com.atelie.ecommerce.api.catalog.dto.ReviewResponse;
import com.atelie.ecommerce.application.service.review.ReviewService;
import com.atelie.ecommerce.application.service.review.ReviewService.PendingReviewProduct;
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.Review;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import com.atelie.ecommerce.infrastructure.security.UserPrincipal;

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
    public ResponseEntity<ReviewResponse> create(@RequestBody ReviewCreateRequest request, Authentication authentication) {
        String userId = null;
        if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal) {
            userId = principal.getId();
        } else if (request.userId() != null) {
            userId = request.userId().toString();
        } else {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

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

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<ReviewResponse>> getByUser(@PathVariable String userId) {
        return ResponseEntity.ok(reviewService.getUserReviews(userId).stream()
                .map(this::toResponse).collect(Collectors.toList()));
    }

    @GetMapping("/user/{userId}/pending")
    public ResponseEntity<List<PendingReviewProduct>> getPending(@PathVariable String userId) {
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

    public record ReviewCreateRequest(
            UUID userId,
            UUID productId,
            UUID orderId,
            Integer rating,
            String comment,
            List<Map<String, String>> media) {
    }
}
