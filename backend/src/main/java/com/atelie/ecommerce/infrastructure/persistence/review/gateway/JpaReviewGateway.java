package com.atelie.ecommerce.infrastructure.persistence.review.gateway;

import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.review.gateway.ReviewGateway;
import com.atelie.ecommerce.infrastructure.persistence.review.JpaReviewRepository;

@Component
@RequiredArgsConstructor
public class JpaReviewGateway implements ReviewGateway {

	private final JpaReviewRepository reviewRepository;

	@Override
	public void deleteByUserId(UUID userId) {
		reviewRepository.deleteByUserId(userId);
	}

	@Override
	public void deleteById(UUID reviewId) {
		reviewRepository.deleteById(reviewId);
	}
}
