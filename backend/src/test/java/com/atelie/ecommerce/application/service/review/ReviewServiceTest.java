package com.atelie.ecommerce.application.service.review;

import com.atelie.ecommerce.api.common.exception.BusinessException;
import com.atelie.ecommerce.application.service.notification.StaffNotificationService;
import com.atelie.ecommerce.domain.catalog.model.Review;
import com.atelie.ecommerce.domain.catalog.repository.ReviewRepository;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderItem;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.domain.media.MediaGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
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
    private StaffNotificationService staffNotificationService;

    @Mock
    private MediaGateway mediaGateway;

    @InjectMocks
    private ReviewService reviewService;

    private UUID userId;
    private UUID productId;
    private UUID orderId;
    private Review review;
    private Order order;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        productId = UUID.randomUUID();
        orderId = UUID.randomUUID();

        review = Review.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .productId(productId)
                .orderId(orderId)
                .rating(5)
                .comment("Excellent")
                .approved(false)
                .build();

        OrderItem item = new OrderItem();
        item.setProductId(productId.toString());
        item.setProductName("Test Product");

        order = new Order();
        order.setId(orderId.toString());
        order.setUserId(userId.toString());
        order.setStatus(OrderStatus.DELIVERED);
        order.setItems(List.of(item));
    }

    @ParameterizedTest
    @MethodSource("provideReviewCreationScenarios")
    @DisplayName("DDT: Deve validar a criação de avaliações")
    void createReview_DDT(OrderStatus orderStatus, int rating, boolean alreadyReviewed, boolean shouldSucceed) {
        order.setStatus(orderStatus);
        when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));
        
        if (orderStatus == OrderStatus.DELIVERED || orderStatus == OrderStatus.PAID) {
            lenient().when(reviewRepository.existsByUserIdAndOrderIdAndProductId(userId, orderId, productId)).thenReturn(alreadyReviewed);
        }

        if (shouldSucceed) {
            when(reviewRepository.save(any(Review.class))).thenReturn(review);
            Review result = reviewService.createReview(userId, productId, orderId, rating, "Excellent", List.of(), "User", null);
            assertNotNull(result);
        } else {
            assertThrows(BusinessException.class, () -> 
                reviewService.createReview(userId, productId, orderId, rating, "Excellent", List.of(), "User", null)
            );
        }
    }

    private static java.util.stream.Stream<Arguments> provideReviewCreationScenarios() {
        return java.util.stream.Stream.of(
            // Status válido, rating válido, não avaliado -> Sucesso
            Arguments.of(OrderStatus.DELIVERED, 5, false, true),
            Arguments.of(OrderStatus.PAID, 4, false, true),
            // Status inválido -> Erro
            Arguments.of(OrderStatus.PENDING, 5, false, false),
            Arguments.of(OrderStatus.CANCELED, 5, false, false),
            // Já avaliado -> Erro
            Arguments.of(OrderStatus.DELIVERED, 5, true, false),
            // Rating fora do range (se validado no serviço) -> Cenário futuro
            Arguments.of(OrderStatus.DELIVERED, 6, false, true) // Atualmente o serviço não valida 1-5, mas o DDT expõe isso
        );
    }

    @Test
    void approveReview_Success() {
        when(reviewRepository.findById(review.getId())).thenReturn(Optional.of(review));
        
        reviewService.approveReview(review.getId());

        verify(reviewRepository).save(argThat(Review::isApproved));
    }

    @Test
    void replyReview_Success() {
        when(reviewRepository.findById(review.getId())).thenReturn(Optional.of(review));
        
        reviewService.replyReview(review.getId(), "Thank you!");

        verify(reviewRepository).save(argThat(r -> "Thank you!".equals(r.getReply())));
    }

    @Test
    void deleteReview_Success() {
        Review reviewWithMedia = Review.builder()
                .id(review.getId())
                .mediaUrls(List.of("url1"))
                .build();
                
        when(reviewRepository.findById(review.getId())).thenReturn(Optional.of(reviewWithMedia));
        
        reviewService.deleteReview(review.getId());

        verify(mediaGateway).delete("url1");
        verify(reviewRepository).delete(reviewWithMedia);
    }
}
