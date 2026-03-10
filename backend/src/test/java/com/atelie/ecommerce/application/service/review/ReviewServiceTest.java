package com.atelie.ecommerce.application.service.review;

import com.atelie.ecommerce.api.common.exception.BusinessException;
import com.atelie.ecommerce.domain.catalog.model.Review;
import com.atelie.ecommerce.domain.catalog.repository.ReviewRepository;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderItem;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductService productService;

    @InjectMocks
    private ReviewService reviewService;

    private String userId;
    private String productId;
    private String orderId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID().toString();
        productId = UUID.randomUUID().toString();
        orderId = UUID.randomUUID().toString();
    }

    @Test
    void createReview_Successful() {
        // Arrange
        Order order = mock(Order.class);
        OrderItem item = mock(OrderItem.class);
        when(order.getUserId()).thenReturn(userId);
        when(order.getStatus()).thenReturn(OrderStatus.DELIVERED);
        when(order.getItems()).thenReturn(List.of(item));
        when(item.getProductId()).thenReturn(productId);
        
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(reviewRepository.existsByUserIdAndOrderIdAndProductId(userId, orderId, productId)).thenReturn(false);
        when(reviewRepository.save(any(Review.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        Review result = reviewService.createReview(userId, productId, orderId, 5, "Great product!", null);

        // Assert
        assertNotNull(result);
        assertEquals(userId, result.getUserId());
        assertEquals(productId, result.getProductId());
        assertEquals(5, result.getRating());
        assertFalse(result.isApproved());
        verify(reviewRepository).save(any(Review.class));
    }

    @Test
    void createReview_AlreadyReviewed_ThrowsException() {
        // Arrange
        Order order = mock(Order.class);
        OrderItem item = mock(OrderItem.class);
        when(order.getUserId()).thenReturn(userId);
        when(order.getStatus()).thenReturn(OrderStatus.DELIVERED);
        when(order.getItems()).thenReturn(List.of(item));
        when(item.getProductId()).thenReturn(productId);
        
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(reviewRepository.existsByUserIdAndOrderIdAndProductId(userId, orderId, productId)).thenReturn(true);

        // Act & Assert
        assertThrows(BusinessException.class, () -> 
            reviewService.createReview(userId, productId, orderId, 5, "Repeat", null)
        );
    }

    @Test
    void createReview_NotPurchased_ThrowsException() {
        // Arrange
        Order order = mock(Order.class);
        when(order.getUserId()).thenReturn(userId);
        when(order.getStatus()).thenReturn(OrderStatus.DELIVERED);
        when(order.getItems()).thenReturn(List.of()); // No items match
        
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));

        // Act & Assert
        BusinessException exception = assertThrows(BusinessException.class, () -> 
            reviewService.createReview(userId, productId, orderId, 5, "Wait", null)
        );
        assertTrue(exception.getMessage().contains("não faz parte deste pedido"));
    }

    @Test
    void approveReview_Successful() {
        // Arrange
        String reviewId = UUID.randomUUID().toString();
        Review existing = Review.builder()
                .id(reviewId)
                .userId(userId)
                .productId(productId)
                .rating(4)
                .approved(false)
                .build();
        
        when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(existing));

        // Act
        reviewService.approveReview(reviewId);

        // Assert
        verify(reviewRepository).save(argThat(Review::isApproved));
    }

    @Test
    void replyReview_Successful() {
        // Arrange
        String reviewId = UUID.randomUUID().toString();
        Review existing = Review.builder()
                .id(reviewId)
                .userId(userId)
                .productId(productId)
                .rating(4)
                .approved(false)
                .build();
        String replyText = "Thank you for your feedback!";
        
        when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(existing));

        // Act
        reviewService.replyReview(reviewId, replyText);

        // Assert
        verify(reviewRepository).save(argThat(r -> 
            r.isApproved() && replyText.equals(r.getReply())
        ));
    }

    @Test
    void getAllReviews_Filtering() {
        // Arrange
        Review r1 = Review.builder().approved(false).build();
        Review r2 = Review.builder().approved(true).reply("Got it").build();
        Review r3 = Review.builder().approved(true).reply("").build();
        
        when(reviewRepository.findAll()).thenReturn(List.of(r1, r2, r3));

        // Act & Assert
        assertEquals(1, reviewService.getAllReviews("pending").size());
        assertEquals(1, reviewService.getAllReviews("replied").size());
        assertEquals(3, reviewService.getAllReviews("all").size());
    }

    @Test
    void getPendingReviews_Successful() {
        // Arrange
        Order order = mock(Order.class);
        OrderItem item = mock(OrderItem.class);
        when(order.getId()).thenReturn(orderId);
        when(order.getStatus()).thenReturn(OrderStatus.DELIVERED);
        when(order.getItems()).thenReturn(List.of(item));
        when(item.getProductId()).thenReturn(productId);
        when(item.getProductName()).thenReturn("Test Product");
        
        when(orderRepository.findByUserId(userId)).thenReturn(List.of(order));
        when(reviewRepository.existsByUserIdAndOrderIdAndProductId(userId, orderId, productId)).thenReturn(false);

        // Act
        List<ReviewService.PendingReviewProduct> pending = reviewService.getPendingReviews(userId);

        // Assert
        assertEquals(1, pending.size());
        assertEquals(productId, pending.get(0).id());
        assertEquals(orderId, pending.get(0).orderId());
    }

    @Test
    void validateEligibility_Legacy_Successful() {
        // Arrange
        Order order = mock(Order.class);
        OrderItem item = mock(OrderItem.class);
        when(order.getStatus()).thenReturn(OrderStatus.PAID);
        when(order.getItems()).thenReturn(List.of(item));
        when(item.getProductId()).thenReturn(productId);
        
        when(orderRepository.findByUserId(userId)).thenReturn(List.of(order));

        // Act & Assert (Should not throw)
        assertDoesNotThrow(() -> reviewService.createReview(userId, productId, null, 5, "Legacy ok", null));
    }

    @Test
    void getProductReviews_Successful() {
        when(reviewRepository.findByProductId(productId)).thenReturn(List.of(Review.builder().build()));
        assertEquals(1, reviewService.getProductReviews(productId).size());
    }

    @Test
    void getUserReviews_Successful() {
        when(reviewRepository.findByUserId(userId)).thenReturn(List.of(Review.builder().build()));
        assertEquals(1, reviewService.getUserReviews(userId).size());
    }

    @Test
    void approveReview_NotFound_ThrowsException() {
        when(reviewRepository.findById(anyString())).thenReturn(Optional.empty());
        assertThrows(BusinessException.class, () -> reviewService.approveReview("none"));
    }

    @Test
    void replyReview_NotFound_ThrowsException() {
        when(reviewRepository.findById(anyString())).thenReturn(Optional.empty());
        assertThrows(BusinessException.class, () -> reviewService.replyReview("none", "hi"));
    }
}
