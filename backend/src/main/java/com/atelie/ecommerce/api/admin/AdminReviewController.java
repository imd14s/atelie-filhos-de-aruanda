package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.application.dto.admin.ReviewReplyRequest;
import com.atelie.ecommerce.application.dto.catalog.ReviewResponse;
import com.atelie.ecommerce.api.catalog.mapper.ReviewMapper;
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.application.service.review.ReviewService;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.Review;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/reviews")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminReviewController {

    private final ReviewService reviewService;
    private final ProductService productService;
    private final ReviewMapper reviewMapper;

    @GetMapping
    public ResponseEntity<Page<ReviewResponse>> getAllReviews(Pageable pageable) {
        Page<Review> reviews = reviewService.getAllReviewsPaginated(pageable);
        return ResponseEntity.ok(reviews.map(this::fetchDetailsAndMap));
    }

    private ReviewResponse fetchDetailsAndMap(Review review) {
        String productName = null;
        String productImage = null;

        if (review.getProductId() != null) {
            Product product = productService.findById(review.getProductId());
            if (product != null) {
                productName = product.getName();
                productImage = (product.getMedia() != null && !product.getMedia().isEmpty()) 
                               ? product.getMedia().get(0).getUrl() : null;
            }
        }

        return reviewMapper.toResponse(review, productName, productImage);
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<Void> approveReview(@PathVariable UUID id) {
        reviewService.approveReview(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/replies")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> replyReview(@PathVariable UUID id, @Valid @RequestBody ReviewReplyRequest body) {
        reviewService.replyReview(id, body.reply());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteReview(@PathVariable UUID id) {
        reviewService.deleteReview(id);
        return ResponseEntity.noContent().build();
    }
}
