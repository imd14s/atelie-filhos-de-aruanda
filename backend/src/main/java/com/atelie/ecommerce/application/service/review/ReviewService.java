package com.atelie.ecommerce.application.service.review;

import com.atelie.ecommerce.api.common.exception.BusinessException;

import com.atelie.ecommerce.domain.catalog.model.Review;
import com.atelie.ecommerce.domain.catalog.repository.ReviewRepository;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.domain.catalog.model.Product;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final OrderRepository orderRepository;

    @Transactional
    public Review createReview(String userId, String productId, Integer rating, String comment,
            List<Map<String, String>> media) {
        // 1. Check eligibility
        validateEligibility(userId, productId);

        // 2. Check if user already reviewed this product
        if (reviewRepository.existsByUserIdAndProductId(userId, productId)) {
            throw new BusinessException("Você já avaliou este produto.");
        }

        // 3. Create Review Domain Model (Pending dashboard moderation)
        Review review = Review.builder()
                .userId(userId)
                .productId(productId)
                .rating(rating)
                .comment(comment != null && comment.length() > 300 ? comment.substring(0, 300) : comment)
                .mediaUrls(media != null ? media.stream().map(m -> m.get("url")).collect(Collectors.toList()) : List.of())
                .createdAt(LocalDateTime.now())
                .approved(false) // Sempre requer aprovação manual do painel admin
                .build();

        return reviewRepository.save(review);
    }

    private void validateEligibility(String userId, String productId) {
        // Business logic should check if product was at least paid by user
        List<Order> orders = orderRepository.findByUserId(userId);
        
        // Permite avaliar se o pedido estiver PAGO ou além (enviado, entregue)
        boolean purchasedAndPaid = orders.stream()
                .filter(o -> o.getStatus() == OrderStatus.PAID || 
                            o.getStatus() == OrderStatus.SHIPPED || 
                            o.getStatus() == OrderStatus.OUT_FOR_DELIVERY ||
                            o.getStatus() == OrderStatus.DELIVERED)
                .flatMap(o -> o.getItems().stream())
                .anyMatch(item -> productId.equals(item.getProductId()) || productId.equals(item.getProductVariantId()));
        
        if (!purchasedAndPaid) {
            throw new BusinessException("Você só pode avaliar produtos que comprou e já tiveram o pagamento aprovado.");
        }
    }

    public List<Review> getProductReviews(String productId) {
        return reviewRepository.findByProductId(productId);
    }

    public List<Review> getUserReviews(String userId) {
        return reviewRepository.findByUserId(userId);
    }

    public List<PendingReviewProduct> getPendingReviews(String userId) {
        List<Order> orders = orderRepository.findByUserId(userId).stream()
                .filter(o -> o.getStatus() == OrderStatus.DELIVERED)
                .collect(Collectors.toList());

        List<PendingReviewProduct> purchasedProducts = orders.stream()
                .flatMap(o -> o.getItems().stream())
                .filter(i -> i.getProductId() != null)
                .map(i -> new PendingReviewProduct(
                        i.getProductId(),
                        i.getProductName(), 
                        i.getProductImage() != null ? List.of(i.getProductImage()) : List.of()))
                .distinct()
                .collect(Collectors.toList());

        return purchasedProducts.stream()
                .filter(p -> !reviewRepository.existsByUserIdAndProductId(userId, p.id()))
                .collect(Collectors.toList());
    }

    public record PendingReviewProduct(String id, String name, List<String> images) {}

    // --- Admin Methods ---

    public List<Review> getAllReviews(boolean onlyPending) {
        return reviewRepository.findAll().stream()
                .filter(r -> !onlyPending || !r.isApproved())
                .collect(Collectors.toList());
    }

    public void approveReview(String reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new BusinessException("Avaliação não encontrada."));
        
        Review updated = Review.builder()
                .id(review.getId())
                .userId(review.getUserId())
                .productId(review.getProductId())
                .rating(review.getRating())
                .comment(review.getComment())
                .mediaUrls(review.getMediaUrls())
                .createdAt(review.getCreatedAt())
                .approved(true)
                .reply(review.getReply())
                .build();
        
        reviewRepository.save(updated);
    }

    public void replyReview(String reviewId, String reply) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new BusinessException("Avaliação não encontrada."));
        
        Review updated = Review.builder()
                .id(review.getId())
                .userId(review.getUserId())
                .productId(review.getProductId())
                .rating(review.getRating())
                .comment(review.getComment())
                .mediaUrls(review.getMediaUrls())
                .createdAt(review.getCreatedAt())
                .approved(true) // Always approve when replying
                .reply(reply)
                .build();
        
        reviewRepository.save(updated);
    }
}
