package com.atelie.ecommerce.domain.catalog.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.domain.catalog.model.Review;

public interface ReviewRepository {
	Review save(Review review);

	Optional<Review> findById(UUID reviewId);

	Page<Review> findByProductId(UUID productId, Pageable pageable);

	List<Review> findByProductIdAndStatus(UUID productId, String status);

	Page<Review> findByUserId(UUID userId, Pageable pageable);

	List<Review> findByUserId(UUID userId);

	boolean existsByUserIdAndOrderIdAndProductId(UUID userId, UUID orderId, UUID productId);

	List<Review> findAll();

	Page<Review> findAll(Pageable pageable);

	Page<Review> findAll(String status, Pageable pageable);

	void deleteById(UUID reviewId);

	void delete(Review review);
}
