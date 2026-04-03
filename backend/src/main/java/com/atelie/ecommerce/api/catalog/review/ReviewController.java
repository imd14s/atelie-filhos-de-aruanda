package com.atelie.ecommerce.api.catalog.review;

import com.atelie.ecommerce.api.catalog.dto.ReviewCreateRequest;
import com.atelie.ecommerce.api.catalog.dto.ReviewMediaRequest;
import com.atelie.ecommerce.api.catalog.dto.ReviewResponse;
import com.atelie.ecommerce.api.catalog.mapper.ReviewMapper;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.application.service.review.ReviewService;
import com.atelie.ecommerce.application.service.review.ReviewService.PendingReviewProduct;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.Review;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/catalog/reviews")
@RequiredArgsConstructor
@Tag(name = "Reviews", description = "Public endpoints for product reviews")
public class ReviewController {

    private final ReviewService reviewService;
    private final ProductService productService;
    private final ReviewMapper reviewMapper;

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Create a new product review")
    public ResponseEntity<ReviewResponse> create(
            @Valid @RequestBody ReviewCreateRequest request,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {

        List<String> mediaUrls = request.media() != null ? request.media().stream()
                .map(ReviewMediaRequest::url)
                .collect(Collectors.toList()) : List.of();

        Review review = reviewService.createReview(
                UUID.fromString(userPrincipal.getId()),
                request.productId(),
                request.orderId(),
                request.rating(),
                request.comment(),
                mediaUrls,
                userPrincipal.getName(),
                userPrincipal.getPhotoUrl()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(mapToResponse(review));
    }

    @GetMapping("/product/{productId}")
    @Operation(summary = "Get all approved reviews for a product")
    public ResponseEntity<List<ReviewResponse>> getByProduct(@PathVariable UUID productId) {
        return ResponseEntity.ok(reviewService.getProductReviews(productId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList()));
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get reviews created by the authenticated user")
    public ResponseEntity<List<ReviewResponse>> getMyReviews(@AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseEntity.ok(reviewService.getUserReviews(UUID.fromString(userPrincipal.getId())).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList()));
    }

    @GetMapping("/me/pending")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get products pending review by the authenticated user")
    public ResponseEntity<List<PendingReviewProduct>> getMyPending(@AuthenticationPrincipal UserPrincipal userPrincipal) {
        return ResponseEntity.ok(reviewService.getPendingReviews(UUID.fromString(userPrincipal.getId())));
    }

    @GetMapping("/check-reviewed")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Check if a product in an order has already been reviewed by the user")
    public ResponseEntity<Boolean> checkProductReviewed(
            @AuthenticationPrincipal UserPrincipal userPrincipal,
            @RequestParam UUID orderId,
            @RequestParam UUID productId) {
        boolean reviewed = reviewService.isProductReviewed(UUID.fromString(userPrincipal.getId()), orderId, productId);
        return ResponseEntity.ok(reviewed);
    }

    private ReviewResponse mapToResponse(Review review) {
        String productName = null;
        String productImage = null;
        try {
            if (review.getProductId() != null) {
                Product product = productService.findById(review.getProductId());
                if (product != null) {
                    productName = product.getName();
                    productImage = (product.getMedia() != null && !product.getMedia().isEmpty()) 
                                   ? product.getMedia().get(0).getUrl() : null;
                }
            }
        } catch (Exception e) {
            // Quietly ignore if product details cannot be fetched for response decoration
        }
        return reviewMapper.toResponse(review, productName, productImage);
    }
}
