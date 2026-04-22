package com.atelie.ecommerce.infrastructure.persistence.review;


import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import com.atelie.ecommerce.domain.catalog.model.Review;
import com.atelie.ecommerce.domain.catalog.repository.ReviewRepository;
import com.atelie.ecommerce.infrastructure.persistence.review.mapper.ReviewPersistenceMapper;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
@Component
@RequiredArgsConstructor
public class JpaReviewRepositoryAdapter implements ReviewRepository {

    private final JpaReviewRepository jpaReviewRepository;
    private final ReviewPersistenceMapper mapper;
    private final EntityManager entityManager;

    @Override
    public Review save(Review review) {
        ReviewEntity entity = mapper.toEntity(review, entityManager);
        ReviewEntity saved = jpaReviewRepository.save(entity);
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<Review> findById(UUID reviewId) {
        return jpaReviewRepository.findById(reviewId).map(mapper::toDomain);
    }

    @Override
    public Page<Review> findByProductId(UUID productId, Pageable pageable) {
        return jpaReviewRepository.findByProductId(productId, pageable).map(mapper::toDomain);
    }

    @Override
    public List<Review> findByProductIdAndStatus(UUID productId, String status) {
        return jpaReviewRepository.findByProductIdAndStatus(productId, status).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Page<Review> findByUserId(UUID userId, Pageable pageable) {
        return jpaReviewRepository.findByUserId(userId, pageable).map(mapper::toDomain);
    }

    @Override
    public List<Review> findByUserId(UUID userId) {
        return jpaReviewRepository.findByUserId(userId).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public boolean existsByUserIdAndOrderIdAndProductId(UUID userId, UUID orderId, UUID productId) {
        return jpaReviewRepository.existsByUserIdAndOrderIdAndProductId(userId, orderId, productId);
    }

    @Override
    public List<Review> findAll() {
        return jpaReviewRepository.findAll().stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Page<Review> findAll(Pageable pageable) {
        return jpaReviewRepository.findAll(pageable).map(mapper::toDomain);
    }

    @Override
    public void deleteById(UUID reviewId) {
        jpaReviewRepository.deleteById(reviewId);
    }

    @Override
    public void delete(Review review) {
        if (review.getReviewId() != null) {
            jpaReviewRepository.deleteById(review.getReviewId());
        }
    }
}
