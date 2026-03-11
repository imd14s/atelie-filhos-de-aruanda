package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.api.catalog.dto.ReviewResponse;
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.application.service.review.ReviewService;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.domain.catalog.model.Review;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/reviews")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminReviewController {

    private final ReviewService reviewService;
    private final ProductService productService;

    @GetMapping
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public ResponseEntity<List<ReviewResponse>> getAllReviews(@RequestParam(required = false) String status) {
        List<Review> reviews = reviewService.getAllReviews(status);
        return ResponseEntity.ok(reviews.stream()
                .map(this::toResponse)
                .collect(Collectors.toList()));
    }

    private ReviewResponse toResponse(Review review) {
        String productName = null;
        String productImage = null;

        try {
            if (review.getProductId() != null && !review.getProductId().trim().isEmpty()) {
                UUID productId = null;
                try {
                    productId = UUID.fromString(review.getProductId());
                } catch (IllegalArgumentException e) {
                    // ID não é um UUID válido
                }

                if (productId != null) {
                    ProductEntity product = productService.findById(productId);
                    if (product != null) {
                        productName = product.getName();
                        productImage = product.getImages() != null && !product.getImages().isEmpty() 
                            ? product.getImages().stream().findFirst().orElse(null) : null;
                    }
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

    @PutMapping("/{id}/approve")
    public ResponseEntity<Void> approveReview(@PathVariable String id) {
        reviewService.approveReview(id);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{id}/reply")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> replyReview(@PathVariable String id, @RequestBody Map<String, String> body) {
        reviewService.replyReview(id, body.get("reply"));
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteReview(@PathVariable String id) {
        reviewService.deleteReview(id);
        return ResponseEntity.noContent().build();
    }
}
