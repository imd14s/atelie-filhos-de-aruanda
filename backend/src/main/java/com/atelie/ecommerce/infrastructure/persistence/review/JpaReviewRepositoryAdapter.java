package com.atelie.ecommerce.infrastructure.persistence.review;

import com.atelie.ecommerce.domain.catalog.model.Review;
import com.atelie.ecommerce.domain.catalog.repository.ReviewRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class JpaReviewRepositoryAdapter implements ReviewRepository {
    private final JpaReviewRepository jpaRepository;
    private final EntityManager entityManager;

    @Override
    public Review save(Review review) {
        ReviewEntity entity = toEntity(review);
        ReviewEntity saved = jpaRepository.save(entity);
        return toDomain(saved);
    }

    @Override
    public Optional<Review> findById(String id) {
        if (id == null || id.isBlank()) return Optional.empty();
        try {
            return jpaRepository.findById(UUID.fromString(id)).map(this::toDomain);
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    @Override
    public List<Review> findByProductId(String productId) {
        if (productId == null || productId.isBlank()) return List.of();
        try {
            return jpaRepository.findByProductIdAndStatus(UUID.fromString(productId), "APPROVED")
                    .stream().map(this::toDomain).collect(Collectors.toList());
        } catch (IllegalArgumentException e) {
            return List.of();
        }
    }

    @Override
    public List<Review> findByUserId(String userId) {
        if (userId == null || userId.isBlank()) return List.of();
        try {
            return jpaRepository.findByUserId(UUID.fromString(userId))
                    .stream().map(this::toDomain).collect(Collectors.toList());
        } catch (IllegalArgumentException e) {
            return List.of();
        }
    }

    @Override
    public boolean existsByUserIdAndOrderIdAndProductId(String userId, String orderId, String productId) {
        if (userId == null || orderId == null || productId == null || 
            userId.isBlank() || orderId.isBlank() || productId.isBlank()) return false;
        try {
            return jpaRepository.existsByUserIdAndOrderIdAndProductId(
                UUID.fromString(userId), UUID.fromString(orderId), UUID.fromString(productId));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    @Override
    public boolean existsByUserIdAndProductId(String userId, String productId) {
        if (userId == null || productId == null || userId.isBlank() || productId.isBlank()) return false;
        try {
            return !jpaRepository.findByUserIdAndProductId(UUID.fromString(userId), UUID.fromString(productId)).isEmpty();
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    @Override
    public List<Review> findAll() {
        return jpaRepository.findAll().stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void deleteById(String id) {
        if (id != null && !id.isBlank()) {
            jpaRepository.deleteById(UUID.fromString(id));
        }
    }

    private ReviewEntity toEntity(Review review) {
        ReviewEntity entity = new ReviewEntity();
        if (review.getId() != null) entity.setId(UUID.fromString(review.getId()));
        
        if (review.getUserId() != null) {
            UserEntity user = entityManager.getReference(UserEntity.class, UUID.fromString(review.getUserId()));
            entity.setUser(user);
        }

        if (review.getProductId() != null) {
            ProductEntity product = entityManager.getReference(ProductEntity.class, UUID.fromString(review.getProductId()));
            entity.setProduct(product);
        }

        if (review.getOrderId() != null) {
            entity.setOrderId(UUID.fromString(review.getOrderId()));
        }

        entity.setRating(review.getRating());
        entity.setComment(review.getComment());
        entity.setCreatedAt(review.getCreatedAt());
        entity.setStatus(review.isApproved() ? "APPROVED" : "PENDING");
        entity.setReply(review.getReply());
        
        if (review.getMediaUrls() != null) {
            List<ReviewMediaEntity> media = review.getMediaUrls().stream().map(url -> {
                ReviewMediaEntity m = new ReviewMediaEntity();
                m.setUrl(url);
                m.setType("IMAGE");
                m.setReview(entity);
                return m;
            }).collect(Collectors.toList());
            entity.setMedia(media);
        }
        
        return entity;
    }

    private Review toDomain(ReviewEntity entity) {
        return Review.builder()
                .id(entity.getId().toString())
                .productId(entity.getProduct().getId().toString())
                .userId(entity.getUser().getId().toString())
                .orderId(entity.getOrderId() != null ? entity.getOrderId().toString() : null)
                .userName(entity.getUser().getName())
                .rating(entity.getRating())
                .comment(entity.getComment())
                .createdAt(entity.getCreatedAt())
                .approved("APPROVED".equals(entity.getStatus()))
                .reply(entity.getReply())
                .userPhotoUrl(entity.getUser() != null ? entity.getUser().getPhotoUrl() : null)
                .mediaUrls(entity.getMedia().stream().map(ReviewMediaEntity::getUrl).collect(Collectors.toList()))
                .build();
    }
}
