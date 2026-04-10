package com.atelie.ecommerce.application.service.review;

import com.atelie.ecommerce.domain.catalog.model.Review;
import com.atelie.ecommerce.domain.catalog.repository.ReviewRepository;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderItem;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.domain.media.MediaGateway;
import com.atelie.ecommerce.application.service.notification.StaffNotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("[DDT] ReviewService - Data-Driven Tests")
class ReviewServiceDDTTest {

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private StaffNotificationService staffNotificationService;

    @Mock
    private MediaGateway mediaGateway;

    @InjectMocks
    private ReviewService reviewService;

    private UUID userId;
    private UUID productId;
    private UUID orderId;
    private Order validOrder;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        productId = UUID.randomUUID();
        orderId = UUID.randomUUID();

        OrderItem item = new OrderItem();
        item.setProductId(productId.toString());
        item.setProductName("Test Product");
        item.setQuantity(1);
        item.setPrice(BigDecimal.valueOf(100));

        validOrder = new Order();
        validOrder.setId(orderId.toString());
        validOrder.setUserId(userId.toString());
        validOrder.setStatus(OrderStatus.DELIVERED);
        validOrder.setItems(List.of(item));
    }

    @Test
    @DisplayName("[CF] Create review with valid data should succeed")
    void createReview_ValidData_ShouldSucceed() {
        when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(validOrder));
        when(reviewRepository.existsByUserIdAndOrderIdAndProductId(userId, orderId, productId)).thenReturn(false);
        when(reviewRepository.save(any(Review.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Review result = reviewService.createReview(
            userId, productId, orderId, 5, "Great product!", null, "John Doe", null
        );

        assertNotNull(result);
        assertEquals(5, result.getRating());
        assertEquals("Great product!", result.getComment());
        verify(reviewRepository).save(any(Review.class));
    }

    @Test
    @DisplayName("[CF] Create review should truncate comment over 300 chars")
    void createReview_LongComment_ShouldTruncate() {
        String longComment = "A".repeat(350);
        String expectedTruncated = "A".repeat(300);

        when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(validOrder));
        when(reviewRepository.existsByUserIdAndOrderIdAndProductId(userId, orderId, productId)).thenReturn(false);
        when(reviewRepository.save(any(Review.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Review result = reviewService.createReview(
            userId, productId, orderId, 5, longComment, null, "John Doe", null
        );

        assertEquals(300, result.getComment().length());
        assertEquals(expectedTruncated, result.getComment());
    }

    @Test
    @DisplayName("[FE] Create review for non-existent order should fail")
    void createReview_NonExistentOrder_ShouldThrowException() {
        when(orderRepository.findById(orderId.toString())).thenReturn(Optional.empty());

        assertThrows(com.atelie.ecommerce.domain.exception.BusinessException.class, () -> {
            reviewService.createReview(userId, productId, orderId, 5, "Comment", null, "John", null);
        });
    }

    @Test
    @DisplayName("[FE] Create review for order belonging to another user should fail")
    void createReview_OrderNotBelongingToUser_ShouldThrowException() {
        validOrder.setUserId(UUID.randomUUID().toString());
        when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(validOrder));

        assertThrows(com.atelie.ecommerce.domain.exception.BusinessException.class, () -> {
            reviewService.createReview(userId, productId, orderId, 5, "Comment", null, "John", null);
        });
    }

    @Test
    @DisplayName("[FE] Create review for order with invalid status should fail")
    void createReview_InvalidOrderStatus_ShouldThrowException() {
        validOrder.setStatus(OrderStatus.PENDING);
        when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(validOrder));

        assertThrows(com.atelie.ecommerce.domain.exception.BusinessException.class, () -> {
            reviewService.createReview(userId, productId, orderId, 5, "Comment", null, "John", null);
        });
    }

    @Test
    @DisplayName("[FE] Create review for product not in order should fail")
    void createReview_ProductNotInOrder_ShouldThrowException() {
        validOrder.setItems(List.of());
        when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(validOrder));

        assertThrows(com.atelie.ecommerce.domain.exception.BusinessException.class, () -> {
            reviewService.createReview(userId, productId, orderId, 5, "Comment", null, "John", null);
        });
    }

    @Test
    @DisplayName("[FE] Create duplicate review should fail")
    void createReview_DuplicateReview_ShouldThrowException() {
        when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(validOrder));
        when(reviewRepository.existsByUserIdAndOrderIdAndProductId(userId, orderId, productId)).thenReturn(true);

        assertThrows(com.atelie.ecommerce.domain.exception.BusinessException.class, () -> {
            reviewService.createReview(userId, productId, orderId, 5, "Comment", null, "John", null);
        });
    }

    @Test
    @DisplayName("[CF] Get product reviews should return paged results")
    void getProductReviews_ValidProduct_ShouldReturnReviews() {
        Review review = Review.builder()
            .id(UUID.randomUUID())
            .productId(productId)
            .rating(5)
            .comment("Great!")
            .build();

        Page<Review> page = new PageImpl<>(List.of(review), PageRequest.of(0, 10), 1);
        when(reviewRepository.findByProductId(productId, PageRequest.of(0, 10))).thenReturn(page);

        Page<Review> result = reviewService.getProductReviews(productId, PageRequest.of(0, 10));

        assertEquals(1, result.getTotalElements());
        assertEquals(5, result.getContent().get(0).getRating());
    }

    @Test
    @DisplayName("[CF] Get user reviews should return paged results")
    void getUserReviews_ValidUser_ShouldReturnReviews() {
        Review review = Review.builder()
            .id(UUID.randomUUID())
            .userId(userId)
            .rating(4)
            .comment("Good!")
            .build();

        Page<Review> page = new PageImpl<>(List.of(review), PageRequest.of(0, 10), 1);
        when(reviewRepository.findByUserId(userId, PageRequest.of(0, 10))).thenReturn(page);

        Page<Review> result = reviewService.getUserReviews(userId, PageRequest.of(0, 10));

        assertEquals(1, result.getTotalElements());
    }

    @Test
    @DisplayName("[CF] Is product reviewed should return boolean")
    void isProductReviewed_ExistingReview_ShouldReturnTrue() {
        when(reviewRepository.existsByUserIdAndOrderIdAndProductId(userId, orderId, productId)).thenReturn(true);

        boolean result = reviewService.isProductReviewed(userId, orderId, productId);

        assertTrue(result);
    }

    @Test
    @DisplayName("[CF] Is product reviewed with no review should return false")
    void isProductReviewed_NoReview_ShouldReturnFalse() {
        when(reviewRepository.existsByUserIdAndOrderIdAndProductId(userId, orderId, productId)).thenReturn(false);

        boolean result = reviewService.isProductReviewed(userId, orderId, productId);

        assertFalse(result);
    }

    @Test
    @DisplayName("[CF] Get pending reviews should return products to review")
    void getPendingReviews_UserWithDeliveredOrders_ShouldReturnProducts() {
        when(orderRepository.findByUserId(userId.toString())).thenReturn(List.of(validOrder));
        when(reviewRepository.existsByUserIdAndOrderIdAndProductId(any(), any(), any())).thenReturn(false);

        List<ReviewService.PendingReviewProduct> result = reviewService.getPendingReviews(userId);

        assertFalse(result.isEmpty());
    }

    @Test
    @DisplayName("[CF] Approve review should succeed")
    void approveReview_ExistingReview_ShouldSucceed() {
        Review review = Review.builder()
            .id(UUID.randomUUID())
            .productId(productId)
            .userId(userId)
            .orderId(orderId)
            .rating(5)
            .comment("Test")
            .approved(false)
            .build();

        when(reviewRepository.findById(review.getId())).thenReturn(Optional.of(review));
        when(reviewRepository.save(any(Review.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertDoesNotThrow(() -> reviewService.approveReview(review.getId()));
        verify(reviewRepository).save(any(Review.class));
    }

    @Test
    @DisplayName("[FE] Approve non-existent review should throw exception")
    void approveReview_NonExistentReview_ShouldThrowException() {
        UUID randomId = UUID.randomUUID();
        when(reviewRepository.findById(randomId)).thenReturn(Optional.empty());

        assertThrows(com.atelie.ecommerce.domain.exception.NotFoundException.class, () -> {
            reviewService.approveReview(randomId);
        });
    }

    @Test
    @DisplayName("[CF] Reply review should succeed")
    void replyReview_ExistingReview_ShouldSucceed() {
        Review review = Review.builder()
            .id(UUID.randomUUID())
            .productId(productId)
            .userId(userId)
            .orderId(orderId)
            .rating(5)
            .comment("Test")
            .reply(null)
            .build();

        when(reviewRepository.findById(review.getId())).thenReturn(Optional.of(review));
        when(reviewRepository.save(any(Review.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertDoesNotThrow(() -> reviewService.replyReview(review.getId(), "Thank you for your feedback!"));
    }

    @Test
    @DisplayName("[CF] Delete review should succeed")
    void deleteReview_ExistingReview_ShouldSucceed() {
        Review review = Review.builder()
            .id(UUID.randomUUID())
            .productId(productId)
            .userId(userId)
            .orderId(orderId)
            .rating(5)
            .comment("Test")
            .mediaUrls(null)
            .build();

        when(reviewRepository.findById(review.getId())).thenReturn(Optional.of(review));

        assertDoesNotThrow(() -> reviewService.deleteReview(review.getId()));
        verify(reviewRepository).delete(review);
    }

    @Test
    @DisplayName("[CF] Delete review with media should delete media files")
    void deleteReview_WithMedia_ShouldDeleteMedia() {
        Review review = Review.builder()
            .id(UUID.randomUUID())
            .productId(productId)
            .userId(userId)
            .orderId(orderId)
            .rating(5)
            .comment("Test")
            .mediaUrls(List.of("http://example.com/image1.jpg", "http://example.com/image2.jpg"))
            .build();

        when(reviewRepository.findById(review.getId())).thenReturn(Optional.of(review));

        assertDoesNotThrow(() -> reviewService.deleteReview(review.getId()));
        verify(mediaGateway).delete("http://example.com/image1.jpg");
        verify(mediaGateway).delete("http://example.com/image2.jpg");
    }

    @Test
    @DisplayName("[CF] Get all reviews with 'pending' status should return only pending")
    void getAllReviews_PendingStatus_ShouldReturnPendingReviews() {
        Review pendingReview = Review.builder()
            .id(UUID.randomUUID())
            .productId(productId)
            .userId(userId)
            .orderId(orderId)
            .rating(5)
            .approved(false)
            .build();

        Review approvedReview = Review.builder()
            .id(UUID.randomUUID())
            .productId(productId)
            .userId(userId)
            .orderId(orderId)
            .rating(5)
            .approved(true)
            .build();

        when(reviewRepository.findAll()).thenReturn(List.of(pendingReview, approvedReview));

        List<Review> result = reviewService.getAllReviews("pending");

        assertEquals(1, result.size());
        assertFalse(result.get(0).isApproved());
    }

    @Test
    @DisplayName("[CF] Get all reviews with 'replied' status should return only replied")
    void getAllReviews_RepliedStatus_ShouldReturnRepliedReviews() {
        Review repliedReview = Review.builder()
            .id(UUID.randomUUID())
            .productId(productId)
            .userId(userId)
            .orderId(orderId)
            .rating(5)
            .reply("Thank you!")
            .build();

        Review notRepliedReview = Review.builder()
            .id(UUID.randomUUID())
            .productId(productId)
            .userId(userId)
            .orderId(orderId)
            .rating(5)
            .reply(null)
            .build();

        when(reviewRepository.findAll()).thenReturn(List.of(repliedReview, notRepliedReview));

        List<Review> result = reviewService.getAllReviews("replied");

        assertEquals(1, result.size());
        assertNotNull(result.get(0).getReply());
    }
}