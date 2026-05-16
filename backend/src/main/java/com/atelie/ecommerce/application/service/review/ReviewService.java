package com.atelie.ecommerce.application.service.review;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;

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
		Review review = Review.builder().id(UUID.randomUUID()).userId(userId).productId(productId).orderId(orderId)
				.userName(userName).userPhotoUrl(userPhotoUrl).rating(rating)
				.comment(comment != null && comment.length() > 300 ? comment.substring(0, 300) : comment)
				.createdAt(LocalDateTime.now()).approved(false) // Pendente de moderação
				.mediaUrls(mediaUrls).build();

		Review savedReview = reviewRepository.save(review);

		// 4. Staff Notification
		try {
			var emailContext = com.atelie.ecommerce.domain.marketing.dto.EmailContext.forProductReview(null, null,
					rating.toString(), comment);
			staffNotificationService.notifyStaff(StaffNotificationType.NEW_PRODUCT_REVIEW, emailContext);
		} catch (Exception exception) {
			// Erro silencioso
		}

		return savedReview;
	}

	/**
	 * Creates a review by admin without eligibility validation (no order/user required).
	 * Review is automatically APPROVED.
	 *
	 * @param productId   the product being reviewed
	 * @param userName    the buyer's name to display
	 * @param userPhotoUrl the buyer's photo URL (nullable)
	 * @param rating      star rating 1-5
	 * @param comment     review text (max 300 chars, truncated if longer)
	 * @param mediaUrls   list of image URLs (max 3)
	 * @return the created Review (always APPROVED)
	 */
	@Transactional
	public Review createAdminReview(UUID productId, String userName, String userPhotoUrl,
			Integer rating, String comment, List<String> mediaUrls) {
		if (productId == null) {
			throw new BusinessException("Product ID is required.");
		}
		if (rating == null || rating < 1 || rating > 5) {
			throw new BusinessException("Rating must be between 1 and 5.");
		}
		if (mediaUrls != null && mediaUrls.size() > 3) {
			throw new BusinessException("Maximum of 3 media URLs allowed.");
		}

		String truncatedComment = comment != null && comment.length() > 300
				? comment.substring(0, 300)
				: comment;

		Review review = Review.builder()
				.id(UUID.randomUUID())
				.productId(productId)
				.userId(null)
				.orderId(null)
				.userName(userName)
				.userPhotoUrl(userPhotoUrl)
				.rating(rating)
				.comment(truncatedComment)
				.createdAt(LocalDateTime.now())
				.approved(true)
				.mediaUrls(mediaUrls != null ? mediaUrls : List.of())
				.build();

		return reviewRepository.save(review);
	}

	private void validateEligibility(UUID userId, UUID productId, UUID orderId) {
		Order order = orderRepository.findById(orderId.toString())
				.orElseThrow(() -> new BusinessException("Pedido não encontrado."));

		if (!order.getUserId().equals(userId.toString())) {
			throw new BusinessException("Este pedido não pertence a você.");
		}

		boolean statusAllowsReview = OrderStatus.PAID.equals(order.getStatus())
				|| OrderStatus.SHIPPED.equals(order.getStatus())
				|| OrderStatus.OUT_FOR_DELIVERY.equals(order.getStatus())
				|| OrderStatus.DELIVERED.equals(order.getStatus());

		if (!statusAllowsReview) {
			throw new BusinessException(
					"Você só pode avaliar produtos de pedidos com pagamento aprovado ou concluídos.");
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
                .filter(customerOrder -> OrderStatus.DELIVERED.equals(customerOrder.getStatus())).toList();

        List<PendingReviewProduct> purchasedProducts = orders.stream().flatMap(customerOrder -> customerOrder.getItems().stream()
            .map(orderItem -> new PendingReviewProduct(UUID.fromString(orderItem.getProductId()), UUID.fromString(customerOrder.getId()),
                orderItem.getProductName(), orderItem.getProductImage() != null ? List.of(orderItem.getProductImage()) : List.of())))
				.collect(Collectors.toList());

    return purchasedProducts.stream()
        .filter(product -> !reviewRepository.existsByUserIdAndOrderIdAndProductId(userId, product.orderId(), product.id()))
				.collect(Collectors.toList());
	}

	public record PendingReviewProduct(UUID id, UUID orderId, String name, List<String> images) {
	}

	public List<Review> getAllReviews(String status) {
		List<Review> allReviews = reviewRepository.findAll();
		if ("pending".equalsIgnoreCase(status)) {
			return allReviews.stream().filter(review -> !review.isApproved()).collect(Collectors.toList());
		} else if ("replied".equalsIgnoreCase(status)) {
			return allReviews.stream()
					.filter(Review::isApproved)
					.collect(Collectors.toList());
		}
		return allReviews;
	}

	public Page<Review> getAllReviewsPaginated(Pageable pageable) {
		return reviewRepository.findAll(pageable);
	}

	public Page<Review> getAllReviewsPaginated(String status, Pageable pageable) {
		return reviewRepository.findAll(status, pageable);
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
			review.getMediaUrls().forEach(mediaGateway::delete);
		}
		reviewRepository.delete(review);
	}

	/**
	 * Creates a review by admin without eligibility validation (no order/user required).
	 * Review is automatically APPROVED.
	 *
	 * @param productId   the product being reviewed
	 * @param userName    the buyer's name to display
	 * @param userPhotoUrl the buyer's photo URL (nullable)
	 * @param rating      star rating 1-5
	 * @param comment     review text (max 300 chars, truncated if longer)
	 * @param mediaUrls   list of image URLs (max 3)
	 * @return the created Review (always APPROVED)
	 */
	@Transactional
	public Review createAdminReview(UUID productId, String userName, String userPhotoUrl,
									Integer rating, String comment, List<String> mediaUrls) {
		if (productId == null) {
			throw new BusinessException("Product ID is required.");
		}
		if (userName == null || userName.isBlank()) {
			throw new BusinessException("User name is required.");
		}
		if (rating == null || rating < 1 || rating > 5) {
			throw new BusinessException("Rating must be between 1 and 5.");
		}
		if (mediaUrls != null && mediaUrls.size() > 3) {
			throw new BusinessException("Maximum 3 images allowed per review.");
		}

		String truncatedComment = (comment != null && comment.length() > 300)
			? comment.substring(0, 300) : comment;

		Review review = Review.builder()
			.id(UUID.randomUUID())
			.productId(productId)
			.userId(null)
			.orderId(null)
			.userName(userName)
			.userPhotoUrl(userPhotoUrl)
			.rating(rating)
			.comment(truncatedComment)
			.mediaUrls(mediaUrls)
			.createdAt(LocalDateTime.now())
			.approved(true)
			.build();

		return reviewRepository.save(review);
	}
}
