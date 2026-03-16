package com.atelie.ecommerce.application.service.review;

import com.atelie.ecommerce.api.common.exception.BusinessException;
import com.atelie.ecommerce.domain.catalog.model.Review;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.infrastructure.persistence.order.OrderItemEntity;
import com.atelie.ecommerce.infrastructure.persistence.review.ReviewEntity;
import com.atelie.ecommerce.infrastructure.persistence.review.JpaReviewRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderRepository;
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentMatchers;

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
    private JpaReviewRepository reviewRepository;

    @Mock
    private JpaOrderRepository orderRepository;

    @Mock
    private ProductService productService;

    @InjectMocks
    private ReviewService reviewService;

    private UUID userId;
    private UUID productId;
    private UUID orderId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        productId = UUID.randomUUID();
        orderId = UUID.randomUUID();
    }

    @Test
    void createReview_Successful() {
        // Arrange
        com.atelie.ecommerce.infrastructure.persistence.order.OrderEntity orderEntity = mock(com.atelie.ecommerce.infrastructure.persistence.order.OrderEntity.class);
        com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity userEntity = mock(com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity.class);
        com.atelie.ecommerce.infrastructure.persistence.order.OrderItemEntity itemEntity = mock(com.atelie.ecommerce.infrastructure.persistence.order.OrderItemEntity.class);
        com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity productEntity = mock(com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity.class);

        when(orderEntity.getUser()).thenReturn(userEntity);
        when(userEntity.getId()).thenReturn(userId);
        when(orderEntity.getStatus()).thenReturn(com.atelie.ecommerce.domain.order.model.OrderStatus.DELIVERED);
        when(orderEntity.getItems()).thenReturn(java.util.Set.of(itemEntity));
        when(itemEntity.getProduct()).thenReturn(productEntity);
        when(productEntity.getId()).thenReturn(productId);
        
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(orderEntity));
        when(reviewRepository.existsByUserIdAndOrderIdAndProductId(userId, orderId, productId)).thenReturn(false);
        
        ReviewEntity savedEntity = new ReviewEntity();
        savedEntity.setId(UUID.randomUUID());
        savedEntity.setUser(userEntity);
        savedEntity.setProduct(productEntity);
        savedEntity.setOrderId(orderId);
        savedEntity.setRating(5);
        savedEntity.setStatus("PENDING");
        
        when(reviewRepository.save(any(ReviewEntity.class))).thenReturn(savedEntity);

        // Act
        Review result = reviewService.createReview(userId.toString(), productId.toString(), orderId.toString(), 5, "Great product!", null);

        // Assert
        assertNotNull(result);
        assertEquals(userEntity.getId().toString(), result.getUserId());
        assertEquals(productEntity.getId().toString(), result.getProductId());
        assertEquals(5, result.getRating());
        assertFalse(result.isApproved());
        verify(reviewRepository).save(any(ReviewEntity.class));
    }

    @Test
    void createReview_AlreadyReviewed_ThrowsException() {
        // Arrange
        com.atelie.ecommerce.infrastructure.persistence.order.OrderEntity orderEntity = mock(com.atelie.ecommerce.infrastructure.persistence.order.OrderEntity.class);
        com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity userEntity = mock(com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity.class);
        com.atelie.ecommerce.infrastructure.persistence.order.OrderItemEntity itemEntity = mock(com.atelie.ecommerce.infrastructure.persistence.order.OrderItemEntity.class);
        com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity productEntity = mock(com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity.class);

        when(orderEntity.getUser()).thenReturn(userEntity);
        when(userEntity.getId()).thenReturn(userId);
        when(orderEntity.getStatus()).thenReturn(com.atelie.ecommerce.domain.order.model.OrderStatus.DELIVERED);
        when(orderEntity.getItems()).thenReturn(java.util.Set.of(itemEntity));
        when(itemEntity.getProduct()).thenReturn(productEntity);
        when(productEntity.getId()).thenReturn(productId);
        
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(orderEntity));
        when(reviewRepository.existsByUserIdAndOrderIdAndProductId(userId, orderId, productId)).thenReturn(true);

        // Act & Assert
        assertThrows(BusinessException.class, () -> 
            reviewService.createReview(userId.toString(), productId.toString(), orderId.toString(), 5, "Repeat", null)
        );
    }

    @Test
    void createReview_NotPurchased_ThrowsException() {
        // Arrange
        com.atelie.ecommerce.infrastructure.persistence.order.OrderEntity orderEntity = mock(com.atelie.ecommerce.infrastructure.persistence.order.OrderEntity.class);
        com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity userEntity = mock(com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity.class);
        com.atelie.ecommerce.infrastructure.persistence.order.OrderItemEntity itemEntity = mock(com.atelie.ecommerce.infrastructure.persistence.order.OrderItemEntity.class);
        when(orderEntity.getUser()).thenReturn(userEntity);
        when(userEntity.getId()).thenReturn(userId);
        when(orderEntity.getStatus()).thenReturn(com.atelie.ecommerce.domain.order.model.OrderStatus.DELIVERED);
        when(orderEntity.getItems()).thenReturn(java.util.Set.of(itemEntity)); 
        
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(orderEntity));

        // Act & Assert
        BusinessException exception = assertThrows(BusinessException.class, () -> 
            reviewService.createReview(userId.toString(), productId.toString(), orderId.toString(), 5, "Wait", null)
        );
        assertTrue(exception.getMessage().contains("não faz parte deste pedido"));
    }

    @Test
    void approveReview_Successful() {
        // Arrange
        UUID reviewId = UUID.randomUUID();
        ReviewEntity existing = new ReviewEntity();
        existing.setId(reviewId);
        
        com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity userEntity = mock(com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity.class);
        lenient().when(userEntity.getId()).thenReturn(userId);
        com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity productEntity = mock(com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity.class);
        lenient().when(productEntity.getId()).thenReturn(productId);
        
        existing.setUser(userEntity);
        existing.setProduct(productEntity);
        existing.setStatus("PENDING");
        when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(existing));

        // Act
        reviewService.approveReview(reviewId.toString());

        // Assert
        verify(reviewRepository).save(any());
    }

    @Test
    void replyReview_Successful() {
        // Arrange
        UUID reviewId = UUID.randomUUID();
        ReviewEntity existing = new ReviewEntity();
        existing.setId(reviewId);
        
        com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity userEntity = mock(com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity.class);
        lenient().when(userEntity.getId()).thenReturn(userId);
        com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity productEntity = mock(com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity.class);
        lenient().when(productEntity.getId()).thenReturn(productId);
        
        existing.setUser(userEntity);
        existing.setProduct(productEntity);
        String replyText = "Thank you for your feedback!";
        when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(existing));

        // Act
        reviewService.replyReview(reviewId.toString(), replyText);

        // Assert
        verify(reviewRepository).save(any());
    }

    @Test
    void getAllReviews_Filtering() {
        // Arrange
        com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity userMock = mock(com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity.class);
        lenient().when(userMock.getId()).thenReturn(userId);
        com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity productMock = mock(com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity.class);
        lenient().when(productMock.getId()).thenReturn(productId);

        ReviewEntity e1 = new ReviewEntity();
        e1.setId(UUID.randomUUID());
        e1.setStatus("PENDING"); e1.setReply(null);
        e1.setUser(userMock);
        e1.setProduct(productMock);
        e1.setRating(5);

        ReviewEntity e2 = new ReviewEntity();
        e2.setId(UUID.randomUUID());
        e2.setStatus("APPROVED"); e2.setReply("Got it");
        e2.setUser(userMock);
        e2.setProduct(productMock);
        e2.setRating(5);

        ReviewEntity e3 = new ReviewEntity();
        e3.setId(UUID.randomUUID());
        e3.setStatus("APPROVED"); e3.setReply("");
        e3.setUser(userMock);
        e3.setProduct(productMock);
        e3.setRating(5);
        
        when(reviewRepository.findAll()).thenReturn(List.of(e1, e2, e3));

        // Act & Assert
        assertEquals(1, reviewService.getAllReviews("pending").size());
        assertEquals(1, reviewService.getAllReviews("replied").size());
        assertEquals(3, reviewService.getAllReviews("all").size());
    }

    @Test
    void getPendingReviews_Successful() {
        // Arrange
        com.atelie.ecommerce.infrastructure.persistence.order.OrderEntity orderEntity = new com.atelie.ecommerce.infrastructure.persistence.order.OrderEntity();
        orderEntity.setId(orderId);
        orderEntity.setStatus(OrderStatus.DELIVERED);
        
        com.atelie.ecommerce.infrastructure.persistence.order.OrderItemEntity itemEntity = new com.atelie.ecommerce.infrastructure.persistence.order.OrderItemEntity();
        com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity productEntity = new com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity();
        productEntity.setId(productId);
        
        itemEntity.setProduct(productEntity);
        itemEntity.setProductName("Test Product");
        orderEntity.setItems(java.util.Set.of(itemEntity));
        
        when(orderRepository.findByUserId(userId)).thenReturn(List.of(orderEntity));
        lenient().when(reviewRepository.existsByUserIdAndOrderIdAndProductId(userId, orderId, productId)).thenReturn(false);

        // Act
        List<ReviewService.PendingReviewProduct> pending = reviewService.getPendingReviews(userId.toString());

        // Assert
        assertEquals(1, pending.size());
        assertEquals(productId.toString(), pending.get(0).id());
        assertEquals(orderId.toString(), pending.get(0).orderId());
    }

    @Test
    void validateEligibility_Legacy_Successful() {
        // Arrange
        com.atelie.ecommerce.infrastructure.persistence.order.OrderEntity orderEntity = mock(com.atelie.ecommerce.infrastructure.persistence.order.OrderEntity.class);
        com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity userEntity = mock(com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity.class);
        com.atelie.ecommerce.infrastructure.persistence.order.OrderItemEntity itemEntity = mock(com.atelie.ecommerce.infrastructure.persistence.order.OrderItemEntity.class);
        com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity productEntity = mock(com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity.class);

        when(orderEntity.getUser()).thenReturn(userEntity);
        lenient().when(userEntity.getId()).thenReturn(userId);
        when(orderEntity.getStatus()).thenReturn(com.atelie.ecommerce.domain.order.model.OrderStatus.PAID);
        when(orderEntity.getItems()).thenReturn(java.util.Set.of(itemEntity));
        when(itemEntity.getProduct()).thenReturn(productEntity);
        lenient().when(productEntity.getId()).thenReturn(productId);
        
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(orderEntity));
        lenient().when(reviewRepository.existsByUserIdAndOrderIdAndProductId(userId, orderId, productId)).thenReturn(false);
        
        ReviewEntity savedEntity = new ReviewEntity();
        savedEntity.setId(UUID.randomUUID());
        savedEntity.setUser(userEntity);
        savedEntity.setProduct(productEntity);
        savedEntity.setOrderId(orderId);
        savedEntity.setRating(5);
        
        lenient().when(reviewRepository.save(any())).thenReturn(savedEntity);

        // Act & Assert (Should not throw)
        assertDoesNotThrow(() -> reviewService.createReview(userId.toString(), productId.toString(), orderId.toString(), 5, "Legacy ok", null));
    }

    @Test
    void getProductReviews_Successful() {
        com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity userEntity = mock(com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity.class);
        lenient().when(userEntity.getId()).thenReturn(userId);
        com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity productEntity = mock(com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity.class);
        lenient().when(productEntity.getId()).thenReturn(productId);

        ReviewEntity review = new ReviewEntity();
        review.setId(UUID.randomUUID());
        review.setUser(userEntity);
        review.setProduct(productEntity);
        review.setRating(5);
        
        when(reviewRepository.findByProductIdAndStatus(productId, "APPROVED")).thenReturn(List.of(review));
        assertEquals(1, reviewService.getProductReviews(productId.toString()).size());
    }

    @Test
    void getUserReviews_Successful() {
        com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity userEntity = mock(com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity.class);
        lenient().when(userEntity.getId()).thenReturn(userId);
        com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity productEntity = mock(com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity.class);
        lenient().when(productEntity.getId()).thenReturn(productId);

        ReviewEntity review = new ReviewEntity();
        review.setId(UUID.randomUUID());
        review.setUser(userEntity);
        review.setProduct(productEntity);
        review.setRating(5);
        
        when(reviewRepository.findByUserId(userId)).thenReturn(List.of(review));
        assertEquals(1, reviewService.getUserReviews(userId.toString()).size());
    }

    @Test
    void approveReview_NotFound_ThrowsException() {
        when(reviewRepository.findById(any())).thenReturn(Optional.empty());
        assertThrows(BusinessException.class, () -> reviewService.approveReview(UUID.randomUUID().toString()));
    }

    @Test
    void replyReview_NotFound_ThrowsException() {
        when(reviewRepository.findById(any())).thenReturn(Optional.empty());
        assertThrows(BusinessException.class, () -> reviewService.replyReview(UUID.randomUUID().toString(), "hi"));
    }
}
