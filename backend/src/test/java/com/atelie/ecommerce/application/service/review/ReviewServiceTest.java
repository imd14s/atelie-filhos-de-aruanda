package com.atelie.ecommerce.application.service.review;

import com.atelie.ecommerce.api.common.exception.BusinessException;
import com.atelie.ecommerce.domain.catalog.model.Review;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.infrastructure.persistence.order.OrderEntity;
import com.atelie.ecommerce.infrastructure.persistence.order.OrderItemEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.review.ReviewEntity;
import com.atelie.ecommerce.infrastructure.persistence.review.JpaReviewRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderRepository;
import com.atelie.ecommerce.application.service.notification.StaffNotificationService;
import com.atelie.ecommerce.infrastructure.service.media.MediaStorageService;
import com.atelie.ecommerce.infrastructure.persistence.review.mapper.ReviewPersistenceMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock private JpaReviewRepository reviewRepository;
    @Mock private JpaOrderRepository orderRepository;
    @Mock private StaffNotificationService staffNotificationService;
    @Mock private MediaStorageService mediaStorageService;
    @Mock private ReviewPersistenceMapper reviewMapper;

    @InjectMocks
    private ReviewService reviewService;

    private static final String VALID_USER_ID = UUID.randomUUID().toString();
    private static final String VALID_PRODUCT_ID = UUID.randomUUID().toString();
    private static final String VALID_ORDER_ID = UUID.randomUUID().toString();

    record CreateReviewTestCase(
        String description,
        String userId,
        String productId,
        String orderId,
        Integer rating,
        String comment,
        List<Map<String, String>> media,
        OrderStatus orderStatus,
        boolean orderBelongsToUser,
        boolean productInOrder,
        boolean alreadyReviewed,
        Class<? extends Exception> expectedException,
        String expectedMessage
    ) {}

    static Stream<CreateReviewTestCase> createReviewScenarios() {
        return Stream.of(
            new CreateReviewTestCase("Sucesso: Review padrão nota 5", 
                VALID_USER_ID, VALID_PRODUCT_ID, VALID_ORDER_ID, 5, "Excelente!", null, 
                OrderStatus.DELIVERED, true, true, false, null, null),
            
            new CreateReviewTestCase("Sucesso: Review com mídia", 
                VALID_USER_ID, VALID_PRODUCT_ID, VALID_ORDER_ID, 4, "Bom", 
                List.of(Map.of("url", "http://img.png", "type", "IMAGE")), 
                OrderStatus.PAID, true, true, false, null, null),

            new CreateReviewTestCase("Erro: OrderId nulo", 
                VALID_USER_ID, VALID_PRODUCT_ID, null, 5, "Erro", null, 
                null, true, true, false, BusinessException.class, "ID do pedido é obrigatório")
        );
    }

    @BeforeEach
    void setUp() {
        lenient().when(reviewMapper.toDomain(any())).thenAnswer(inv -> {
            ReviewEntity e = inv.getArgument(0);
            if (e == null) return null;
            return Review.builder()
                .id(e.getId().toString())
                .rating(e.getRating())
                .comment(e.getComment())
                .mediaUrls(new ArrayList<>())
                .build();
        });
    }

    @ParameterizedTest(name = "{index} => {0}")
    @MethodSource("createReviewScenarios")
    void createReview_Ddt(CreateReviewTestCase testCase) {
        // Arrange
        if (testCase.orderId() != null) {
            UUID orderUuid = UUID.fromString(testCase.orderId());
            OrderEntity orderEntity = new OrderEntity();
            orderEntity.setId(orderUuid);
            orderEntity.setStatus(testCase.orderStatus());
            
            com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity userEntity = new com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity();
            userEntity.setId(testCase.orderBelongsToUser() ? UUID.fromString(testCase.userId()) : UUID.randomUUID());
            orderEntity.setUser(userEntity);

            OrderItemEntity item = new OrderItemEntity();
            ProductEntity p = new ProductEntity();
            p.setId(testCase.productInOrder() ? UUID.fromString(testCase.productId()) : UUID.randomUUID());
            item.setProduct(p);
            orderEntity.setItems(Set.of(item));
            
            when(orderRepository.findById(orderUuid)).thenReturn(Optional.of(orderEntity));
        }

        if (testCase.expectedException() == null || testCase.alreadyReviewed()) {
            UUID uId = UUID.fromString(testCase.userId());
            UUID pId = UUID.fromString(testCase.productId());
            UUID oId = testCase.orderId() != null ? UUID.fromString(testCase.orderId()) : null;
            if (oId != null) {
                lenient().when(reviewRepository.existsByUserIdAndOrderIdAndProductId(uId, oId, pId)).thenReturn(testCase.alreadyReviewed());
            }
        }

        if (testCase.expectedException() == null) {
            ReviewEntity saved = new ReviewEntity();
            saved.setId(UUID.randomUUID());
            saved.setRating(testCase.rating());
            saved.setComment(testCase.comment());
            
            com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity u = new com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity();
            u.setId(UUID.fromString(testCase.userId()));
            saved.setUser(u);
            
            ProductEntity p = new ProductEntity();
            p.setId(UUID.fromString(testCase.productId()));
            saved.setProduct(p);
            
            when(reviewRepository.save(any(ReviewEntity.class))).thenReturn(saved);
        }

        // Act & Assert
        if (testCase.expectedException() != null) {
            assertThrows(testCase.expectedException(), () -> 
                reviewService.createReview(testCase.userId(), testCase.productId(), testCase.orderId(), testCase.rating(), testCase.comment(), testCase.media())
            );
        } else {
            Review result = reviewService.createReview(testCase.userId(), testCase.productId(), testCase.orderId(), testCase.rating(), testCase.comment(), testCase.media());
            assertNotNull(result);
            verify(reviewRepository).save(any(ReviewEntity.class));
        }
    }

    @Test
    void getPendingReviews_Success() {
        UUID uId = UUID.fromString(VALID_USER_ID);
        OrderEntity order = new OrderEntity();
        order.setId(UUID.randomUUID());
        order.setStatus(OrderStatus.DELIVERED);
        
        OrderItemEntity item = new OrderItemEntity();
        ProductEntity product = new ProductEntity();
        product.setId(UUID.fromString(VALID_PRODUCT_ID));
        item.setProduct(product);
        item.setProductName("Test");
        order.setItems(Set.of(item));
        
        when(orderRepository.findByUserId(uId)).thenReturn(List.of(order));
        
        var results = reviewService.getPendingReviews(VALID_USER_ID);
        assertFalse(results.isEmpty());
        assertEquals(VALID_PRODUCT_ID, results.get(0).id());
    }
}
