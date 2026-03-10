package com.atelie.ecommerce.domain.catalog.repository;

import com.atelie.ecommerce.domain.catalog.model.Review;
import java.util.List;
import java.util.Optional;

public interface ReviewRepository {
    Review save(Review review);
    Optional<Review> findById(String id);
    List<Review> findByProductId(String productId);
    List<Review> findByUserId(String userId);
    boolean existsByUserIdAndOrderIdAndProductId(String userId, String orderId, String productId);
    boolean existsByUserIdAndProductId(String userId, String productId);
    List<Review> findAll();
    void deleteById(String id);
}
