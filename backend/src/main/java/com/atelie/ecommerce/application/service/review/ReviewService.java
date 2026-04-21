package com.atelie.ecommerce.application.service.review;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.service.notification.StaffNotificationService;
import com.atelie.ecommerce.domain.catalog.model.Review;
import com.atelie.ecommerce.domain.catalog.repository.ReviewRepository;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.media.MediaGateway;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationType;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final OrderRepository orderRepository;
    private final StaffNotificationService staffNotificationService;
    private final MediaGateway mediaGateway;

    @Transactional
    public Review createReview(UUID userId, UUID productId, UUID orderId, Integer rating, String comment,
            List<String> mediaUrls, String userName, String userPhotoUrl) {
        
        // 1. Check eligibility
        validateEligibility(userId, productId, orderId);

        // 2. Check if user already reviewed this product for THIS order
        if (reviewRepository.existsByUserIdAndOrderIdAndProductId(userId, orderId, productId)) {
            throw new BusinessException("Você já avaliou este produto para este pedido.");
        }

        // 3. Create Review Domain Model
        Review review = Review.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .productId(productId)
                .orderId(orderId)
                .userName(userName)
                .userPhotoUrl(userPhotoUrl)
                .rating(rating)
                .comment(comment != null && comment.length() > 300 ? comment.substring(0, 300) : comment)
                .createdAt(LocalDateTime.now())
                .approved(false) // Pendente de moderação
                .mediaUrls(mediaUrls)
                .build();

        Review savedReview = reviewRepository.save(review);

        // 4. Staff Notification
        try {
            var emailContext = com.atelie.ecommerce.domain.marketing.dto.EmailContext.forProductReview(
                null, null, rating.toString(), comment
            );
            staffNotificationService.notifyStaff(StaffNotificationType.NEW_PRODUCT_REVIEW, emailContext);
        } catch (Exception e) {
            // Erro silencioso
        }

        return savedReview;
    }

    private void validateEligibility(UUID userId, UUID productId, UUID orderId) {
        Order order = orderRepository.findById(orderId.toString())
                .orElseThrow(() -> new BusinessException("Pedido não encontrado."));

        if (!order.getUserId().equals(userId.toString())) {
            throw new BusinessException("Este pedido não pertence a você.");
        }

        boolean statusAllowsReview = OrderStatus.PAID.equals(order.getStatus()) || 
                                   OrderStatus.SHIPPED.equals(order.getStatus()) || 
                                   OrderStatus.OUT_FOR_DELIVERY.equals(order.getStatus()) ||
                                   OrderStatus.DELIVERED.equals(order.getStatus());

        if (!statusAllowsReview) {
            throw new BusinessException("Você só pode avaliar produtos de pedidos com pagamento aprovado ou concluídos.");
        }

        boolean containsProduct = order.getItems().stream()
                .anyMatch(item -> productId.toString().equals(item.getProductId()));

        if (!containsProduct) {
            throw new BusinessException("Este produto não faz parte deste pedido.");
        }
    }

    public Page<Review> getProductReviews(UUID productId, Pageable pageable) {
        return reviewRepository.findByProductId(productId, pageable);
    }

    public Page<Review> getUserReviews(UUID userId, Pageable pageable) {
        return reviewRepository.findByUserId(userId, pageable);
    }

    public boolean isProductReviewed(UUID userId, UUID orderId, UUID productId) {
        return reviewRepository.existsByUserIdAndOrderIdAndProductId(userId, orderId, productId);
    }

    public List<PendingReviewProduct> getPendingReviews(UUID userId) {
        List<Order> orders = orderRepository.findByUserId(userId.toString()).stream()
                .filter(o -> OrderStatus.DELIVERED.equals(o.getStatus()))
                .toList();

        List<PendingReviewProduct> purchasedProducts = orders.stream()
                .flatMap(o -> o.getItems().stream().map(i -> new PendingReviewProduct(
                        UUID.fromString(i.getProductId()),
                        UUID.fromString(o.getId()),
                        i.getProductName(),
                        i.getProductImage() != null ? List.of(i.getProductImage()) : List.of()
                )))
                .collect(Collectors.toList());

        return purchasedProducts.stream()
                .filter(p -> !reviewRepository.existsByUserIdAndOrderIdAndProductId(
                        userId, p.orderId(), p.id()))
                .collect(Collectors.toList());
    }

    public record PendingReviewProduct(UUID id, UUID orderId, String name, List<String> images) {}

    public List<Review> getAllReviews(String status) {
        List<Review> allReviews = reviewRepository.findAll();
        if ("pending".equalsIgnoreCase(status)) {
            return allReviews.stream().filter(review -> !review.isApproved()).collect(Collectors.toList());
        } else if ("replied".equalsIgnoreCase(status)) {
            return allReviews.stream().filter(review -> review.getReply() != null && !review.getReply().trim().isEmpty()).collect(Collectors.toList());
        }
        return allReviews;
    }

    public Page<Review> getAllReviewsPaginated(Pageable pageable) {
        return reviewRepository.findAll(pageable);
    }

    @Transactional
    public void approveReview(UUID reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new NotFoundException("Avaliação não encontrada."));
        
        Review updated = review.approve();
        reviewRepository.save(updated);
    }

    @Transactional
    public void replyReview(UUID reviewId, String reply) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new NotFoundException("Avaliação não encontrada."));
        
        Review updated = review.withReply(reply);
        // Note: You might want to also approve it here if not already approved
        reviewRepository.save(updated);
    }

    @Transactional
    public void deleteReview(UUID reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new NotFoundException("Avaliação não encontrada."));
        
        if (review.getMediaUrls() != null) {
            for (String mediaUrl : review.getMediaUrls()) {
                mediaGateway.delete(mediaUrl);
            }
        }

        reviewRepository.delete(review);
    }
}
