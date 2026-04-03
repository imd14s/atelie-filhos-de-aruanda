package com.atelie.ecommerce.domain.catalog.repository;

import com.atelie.ecommerce.domain.catalog.model.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReviewRepository {
    Review save(Review review);
    Optional<Review> findById(UUID id);
    Page<Review> findByProductId(UUID productId, Pageable pageable);
    List<Review> findByProductIdAndStatus(UUID productId, String status);
    List<Review> findByUserId(UUID userId);
    boolean existsByUserIdAndOrderIdAndProductId(UUID userId, UUID orderId, UUID productId);
    List<Review> findAll();
    void deleteById(UUID id);
    void delete(Review review);
}
