package com.atelie.ecommerce.infrastructure.persistence.review.mapper;


import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import com.atelie.ecommerce.domain.catalog.model.Review;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.review.ReviewEntity;
import com.atelie.ecommerce.infrastructure.persistence.review.ReviewMediaEntity;
import jakarta.persistence.EntityManager;
@Component
public class ReviewPersistenceMapper {

    public Review toDomain(ReviewEntity entity) {
        if (entity == null) return null;

        return Review.builder()
                .reviewId(entity.getId())
                .userId(entity.getUser() != null ? entity.getUser().getId() : null)
                .productId(entity.getProduct() != null ? entity.getProduct().getId() : null)
                .orderId(entity.getOrderId())
                .userName(entity.getUser() != null ? entity.getUser().getName() : null)
                .userPhotoUrl(entity.getUser() != null ? entity.getUser().getPhotoUrl() : null)
                .rating(entity.getRating())
                .comment(entity.getComment())
                .mediaUrls(entity.getMedia() != null ? 
                        entity.getMedia().stream().map(ReviewMediaEntity::getUrl).collect(Collectors.toList()) : 
                        List.of())
                .createdAt(entity.getCreatedAt())
                .approved("APPROVED".equals(entity.getStatus()))
                .reply(entity.getReply())
                .build();
    }

    public ReviewEntity toEntity(Review domain, EntityManager entityManager) {
        if (domain == null) return null;

        ReviewEntity entity = new ReviewEntity();
        entity.setId(domain.getReviewId());
        entity.setOrderId(domain.getOrderId());
        entity.setRating(domain.getRating());
        entity.setComment(domain.getComment());
        entity.setStatus(domain.isApproved() ? "APPROVED" : "PENDING");
        entity.setCreatedAt(domain.getCreatedAt());
        entity.setReply(domain.getReply());

        if (domain.getUserId() != null) {
            entity.setUser(entityManager.getReference(UserEntity.class, domain.getUserId()));
        }

        if (domain.getProductId() != null) {
            entity.setProduct(entityManager.getReference(ProductEntity.class, domain.getProductId()));
        }

        if (domain.getMediaUrls() != null) {
            List<ReviewMediaEntity> mediaEntities = domain.getMediaUrls().stream()
                    .map(url -> {
                        ReviewMediaEntity media = new ReviewMediaEntity();
                        media.setId(UUID.randomUUID());
                        media.setReview(entity);
                        media.setUrl(url);
                        media.setType("IMAGE"); // Default
                        return media;
                    })
                    .collect(Collectors.toList());
            entity.setMedia(mediaEntities);
        }

        return entity;
    }
}
