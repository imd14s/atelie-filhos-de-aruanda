package com.atelie.ecommerce.application.service.review;

import com.atelie.ecommerce.api.common.exception.BusinessException;

import com.atelie.ecommerce.domain.catalog.model.Review;
import com.atelie.ecommerce.domain.catalog.repository.ReviewRepository;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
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
@Transactional(readOnly = true)
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final OrderRepository orderRepository;
    private final ProductService productService;

    @Transactional
    public Review createReview(String userId, String productId, String orderId, Integer rating, String comment,
            List<Map<String, String>> media) {
        // 1. Check eligibility
        validateEligibility(userId, productId, orderId);

        // 2. Check if user already reviewed this product for THIS order
        if (orderId != null && reviewRepository.existsByUserIdAndOrderIdAndProductId(userId, orderId, productId)) {
            throw new BusinessException("Você já avaliou este produto para este pedido.");
        } else if (orderId == null && reviewRepository.existsByUserIdAndProductId(userId, productId)) {
            // Fallback para comportamento antigo se orderId não for fornecido
            throw new BusinessException("Você já avaliou este produto.");
        }

        // 3. Create Review Domain Model (Pending dashboard moderation)
        Review review = Review.builder()
                .userId(userId)
                .productId(productId)
                .orderId(orderId)
                .rating(rating)
                .comment(comment != null && comment.length() > 300 ? comment.substring(0, 300) : comment)
                .mediaUrls(media != null ? media.stream().map(m -> m.get("url")).collect(Collectors.toList()) : List.of())
                .createdAt(LocalDateTime.now())
                .approved(false) // Sempre requer aprovação manual do painel admin
                .build();

        return reviewRepository.save(review);
    }

    private void validateEligibility(String userId, String productId, String orderId) {
        if (orderId == null) {
            // Comportamento legado para compatibilidade
            List<Order> orders = orderRepository.findByUserId(userId);
            boolean purchasedAndPaid = orders.stream()
                .filter(o -> o.getStatus() == OrderStatus.PAID || 
                            o.getStatus() == OrderStatus.SHIPPED || 
                            o.getStatus() == OrderStatus.OUT_FOR_DELIVERY ||
                            o.getStatus() == OrderStatus.DELIVERED)
                .flatMap(o -> o.getItems().stream())
                .anyMatch(item -> productId.equals(item.getProductId()));
            
            if (!purchasedAndPaid) {
                throw new BusinessException("Você só pode avaliar produtos que comprou e já tiveram o pagamento aprovado.");
            }
            return;
        }

        // Validação estrita por pedido
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException("Pedido não encontrado."));

        if (!order.getUserId().equals(userId)) {
            throw new BusinessException("Este pedido não pertence a você.");
        }

        boolean statusAllowsReview = order.getStatus() == OrderStatus.PAID || 
                                   order.getStatus() == OrderStatus.SHIPPED || 
                                   order.getStatus() == OrderStatus.OUT_FOR_DELIVERY ||
                                   order.getStatus() == OrderStatus.DELIVERED;

        if (!statusAllowsReview) {
            throw new BusinessException("Você só pode avaliar produtos de pedidos com pagamento aprovado ou concluídos.");
        }

        boolean containsProduct = order.getItems().stream()
                .anyMatch(item -> productId.equals(item.getProductId()) || productId.equals(item.getProductVariantId()));

        if (!containsProduct) {
            throw new BusinessException("Este produto não faz parte deste pedido.");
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

        record OrderItemPair(String orderId, com.atelie.ecommerce.domain.order.model.OrderItem item) {}

        List<PendingReviewProduct> purchasedProducts = orders.stream()
                .flatMap(o -> o.getItems().stream().map(i -> new OrderItemPair(o.getId(), i)))
                .filter(pair -> pair.item.getProductId() != null)
                .map(pair -> new PendingReviewProduct(
                        pair.item.getProductId(),
                        pair.orderId,
                        pair.item.getProductName(), 
                        pair.item.getProductImage() != null ? List.of(pair.item.getProductImage()) : List.of()))
                .collect(Collectors.toList());

        return purchasedProducts.stream()
                .filter(p -> !reviewRepository.existsByUserIdAndOrderIdAndProductId(userId, p.orderId(), p.id()))
                .collect(Collectors.toList());
    }

    public record PendingReviewProduct(String id, String orderId, String name, List<String> images) {}

    // --- Admin Methods ---

    public List<Review> getAllReviews(String status) {
        return reviewRepository.findAll().stream()
                .filter(r -> {
                    if ("pending".equalsIgnoreCase(status)) {
                        return !r.isApproved();
                    } else if ("replied".equalsIgnoreCase(status)) {
                        return r.getReply() != null && !r.getReply().trim().isEmpty();
                    }
                    return true;
                })
                .collect(Collectors.toList());
    }

    @Transactional
    public void approveReview(String reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new BusinessException("Avaliação não encontrada."));
        
        Review updated = Review.builder()
                .id(review.getId())
                .userId(review.getUserId())
                .productId(review.getProductId())
                .orderId(review.getOrderId())
                .rating(review.getRating())
                .comment(review.getComment())
                .mediaUrls(review.getMediaUrls())
                .createdAt(review.getCreatedAt())
                .approved(true)
                .reply(review.getReply())
                .build();
        
        reviewRepository.save(updated);
    }

    @Transactional
    public void replyReview(String reviewId, String reply) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new BusinessException("Avaliação não encontrada."));
        
        Review updated = Review.builder()
                .id(review.getId())
                .userId(review.getUserId())
                .productId(review.getProductId())
                .orderId(review.getOrderId())
                .rating(review.getRating())
                .comment(review.getComment())
                .mediaUrls(review.getMediaUrls())
                .createdAt(review.getCreatedAt())
                .approved(true) // Always approve when replying
                .reply(reply)
                .build();
        
        reviewRepository.save(updated);
    }

    @Transactional
    public void deleteReview(String reviewId) {
        reviewRepository.deleteById(reviewId);
    }
}
