package com.atelie.ecommerce.api.admin;

import java.util.UUID;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.atelie.ecommerce.api.catalog.mapper.ReviewMapper;
import com.atelie.ecommerce.application.dto.admin.ReviewReplyRequest;
import com.atelie.ecommerce.application.dto.catalog.ReviewResponse;
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.application.service.review.ReviewService;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.Review;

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
    public ResponseEntity<Void> approveReview(@PathVariable UUID entityId) {
        reviewService.approveReview(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/replies")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> replyReview(@PathVariable UUID entityId, @Valid @RequestBody ReviewReplyRequest body) {
        reviewService.replyReview(id, body.reply());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteReview(@PathVariable UUID entityId) {
        reviewService.deleteReview(id);
        return ResponseEntity.noContent().build();
    }
}
