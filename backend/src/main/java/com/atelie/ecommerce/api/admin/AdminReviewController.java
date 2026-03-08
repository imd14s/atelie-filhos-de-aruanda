package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.application.service.review.ReviewService;
import com.atelie.ecommerce.domain.catalog.model.Review;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/reviews")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminReviewController {

    private final ReviewService reviewService;

    @GetMapping
    public ResponseEntity<List<Review>> getAllReviews(@RequestParam(defaultValue = "false") boolean onlyPending) {
        return ResponseEntity.ok(reviewService.getAllReviews(onlyPending));
    }

    @PutMapping("/{id}/approve")
    public ResponseEntity<Void> approveReview(@PathVariable String id) {
        reviewService.approveReview(id);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{id}/reply")
    public ResponseEntity<Void> replyReview(@PathVariable String id, @RequestBody Map<String, String> body) {
        String reply = body.get("reply");
        reviewService.replyReview(id, reply);
        return ResponseEntity.ok().build();
    }
}
