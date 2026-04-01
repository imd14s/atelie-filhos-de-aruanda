package com.atelie.ecommerce.application.service.review;

import com.atelie.ecommerce.api.common.exception.BusinessException;

import com.atelie.ecommerce.domain.catalog.model.Review;
import com.atelie.ecommerce.infrastructure.persistence.review.ReviewEntity;
import com.atelie.ecommerce.infrastructure.persistence.review.JpaReviewRepository;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.infrastructure.persistence.order.OrderEntity;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderRepository;
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.application.service.notification.StaffNotificationService;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationType;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.review.ReviewMediaEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewService {

    private final JpaReviewRepository reviewRepository;
    private final JpaOrderRepository orderRepository;
    private final ProductService productService;
    private final StaffNotificationService staffNotificationService;
    private final com.atelie.ecommerce.infrastructure.service.media.MediaStorageService mediaStorageService;

    @Transactional
    public Review createReview(String userId, String productId, String orderId, Integer rating, String comment,
            List<Map<String, String>> media) {
        // 1. Check eligibility
        validateEligibility(userId, productId, orderId);

        // 2. Check if user already reviewed this product for THIS order
        if (orderId != null && reviewRepository.existsByUserIdAndOrderIdAndProductId(UUID.fromString(userId), UUID.fromString(orderId), UUID.fromString(productId))) {
            throw new BusinessException("Você já avaliou este produto para este pedido.");
        } else if (orderId == null && reviewRepository.findByUserIdAndProductId(UUID.fromString(userId), UUID.fromString(productId)).size() > 0) {
            // Se findByUserIdAndProductId retornar algo, já existe
            throw new BusinessException("Você já avaliou este produto.");
        }

        // 3. Create Review Entity
        ReviewEntity entity = new ReviewEntity();
        entity.setId(UUID.randomUUID());
        
        // Configura relações básicas (proxy/lazy)
        com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity user = new com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity();
        user.setId(UUID.fromString(userId));
        entity.setUser(user);
        
        ProductEntity product = new ProductEntity();
        product.setId(UUID.fromString(productId));
        entity.setProduct(product);
        
        if (orderId != null) {
            entity.setOrderId(UUID.fromString(orderId));
        }
        
        entity.setRating(rating);
        entity.setComment(comment != null && comment.length() > 300 ? comment.substring(0, 300) : comment);
        entity.setCreatedAt(LocalDateTime.now());
        entity.setStatus("PENDING");
        
        if (media != null) {
            for (Map<String, String> m : media) {
                ReviewMediaEntity mediaEntity = new ReviewMediaEntity();
                mediaEntity.setReview(entity);
                mediaEntity.setUrl(m.get("url"));
                mediaEntity.setType(m.getOrDefault("type", "IMAGE"));
                entity.getMedia().add(mediaEntity);
            }
        }

        Review savedReview = toDomain(reviewRepository.save(entity));

        // Notificação Staff
        try {
            // Carregar dados reais para a notificação (evitar proxies vazios)
            var userEntity = entity.getUser();
            var productEntity = entity.getProduct();
            
            staffNotificationService.notifyStaff(
                StaffNotificationType.NEW_PRODUCT_REVIEW,
                java.util.Map.of(
                    "product_name", productEntity.getName() != null ? productEntity.getName() : "Produto #" + productId,
                    "customer_name", userEntity.getName() != null ? userEntity.getName() : "Cliente #" + userId,
                    "rating", entity.getRating().toString(),
                    "comment_content", entity.getComment() != null ? entity.getComment() : ""
                )
            );
        } catch (Exception e) {
            // Erro silencioso nas notificações para não quebrar o fluxo principal
        }

        return savedReview;
    }

    private void validateEligibility(String userId, String productId, String orderId) {
        if (orderId == null) {
            throw new BusinessException("O ID do pedido é obrigatório para realizar uma avaliação.");
        }

        // Validação estrita por pedido
        OrderEntity order = orderRepository.findById(UUID.fromString(orderId))
                .orElseThrow(() -> new BusinessException("Pedido não encontrado."));

        if (!order.getUser().getId().equals(UUID.fromString(userId))) {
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
                .anyMatch(item -> (item.getProduct() != null && productId.equals(item.getProduct().getId().toString())) || 
                                 (item.getVariant() != null && productId.equals(item.getVariant().getId().toString())));

        if (!containsProduct) {
            throw new BusinessException("Este produto não faz parte deste pedido.");
        }
    }

    public List<Review> getProductReviews(String productId) {
        return reviewRepository.findByProductIdAndStatus(UUID.fromString(productId), "APPROVED").stream().map(this::toDomain).toList();
    }

    public List<Review> getUserReviews(String userId) {
        return reviewRepository.findByUserId(UUID.fromString(userId)).stream().map(this::toDomain).toList();
    }

    public List<PendingReviewProduct> getPendingReviews(String userId) {
        List<OrderEntity> orders = orderRepository.findByUserId(UUID.fromString(userId)).stream()
                .filter(o -> com.atelie.ecommerce.domain.order.model.OrderStatus.DELIVERED.equals(o.getStatus()))
                .toList();

        record OrderItemPair(String orderId, com.atelie.ecommerce.infrastructure.persistence.order.OrderItemEntity item) {}

        List<PendingReviewProduct> purchasedProducts = orders.stream()
                .flatMap(o -> o.getItems().stream().map(i -> new OrderItemPair(o.getId().toString(), i)))
                .filter(pair -> pair.item().getProduct() != null || (pair.item().getVariant() != null && pair.item().getVariant().getProduct() != null))
                .map(pair -> {
                    ProductEntity p = pair.item().getProduct() != null ? pair.item().getProduct() : pair.item().getVariant().getProduct();
                    return new PendingReviewProduct(
                        p.getId().toString(),
                        pair.orderId(),
                        pair.item().getProductName(), 
                        (p.getImages() != null && !p.getImages().isEmpty()) 
                            ? List.of(p.getImages().stream().findFirst().orElse("")) : List.of());
                })
                .collect(Collectors.toList());

        return purchasedProducts.stream()
                .filter(p -> !reviewRepository.existsByUserIdAndOrderIdAndProductId(UUID.fromString(userId), UUID.fromString(p.orderId()), UUID.fromString(p.id())))
                .collect(Collectors.toList());
    }

    public record PendingReviewProduct(String id, String orderId, String name, List<String> images) {}

    private record OrderItemPair(String orderId, com.atelie.ecommerce.infrastructure.persistence.order.OrderItemEntity item) {}

    // --- Admin Methods ---

    public List<Review> getAllReviews(String status) {
        return reviewRepository.findAll().stream()
                .map(this::toDomain)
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
        ReviewEntity entity = reviewRepository.findById(UUID.fromString(reviewId))
                .orElseThrow(() -> new BusinessException("Avaliação não encontrada."));
        
        entity.setStatus("APPROVED");
        reviewRepository.save(entity);
    }

    @Transactional
    public void replyReview(String reviewId, String reply) {
        ReviewEntity entity = reviewRepository.findById(UUID.fromString(reviewId))
                .orElseThrow(() -> new BusinessException("Avaliação não encontrada."));
        
        entity.setReply(reply);
        entity.setStatus("APPROVED"); // Sempre aprova ao responder
        
        reviewRepository.save(entity);
    }

    @Transactional
    public void deleteReview(String reviewId) {
        ReviewEntity entity = reviewRepository.findById(UUID.fromString(reviewId))
                .orElseThrow(() -> new BusinessException("Avaliação não encontrada."));
        
        // Deletar mídias físicas no Cloudinary
        if (entity.getMedia() != null) {
            for (ReviewMediaEntity m : entity.getMedia()) {
                mediaStorageService.delete(m.getUrl());
            }
        }

        reviewRepository.delete(entity);
    }

    private Review toDomain(ReviewEntity entity) {
        return Review.builder()
                .id(entity.getId().toString())
                .userId(entity.getUser().getId().toString())
                .productId(entity.getProduct().getId().toString())
                .orderId(entity.getOrderId() != null ? entity.getOrderId().toString() : null)
                .rating(entity.getRating())
                .comment(entity.getComment())
                .mediaUrls(entity.getMedia() != null ? entity.getMedia().stream().map(ReviewMediaEntity::getUrl).collect(Collectors.toList()) : List.of())
                .createdAt(entity.getCreatedAt())
                .approved("APPROVED".equals(entity.getStatus()))
                .reply(entity.getReply())
                .build();
    }
}
