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
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.infrastructure.service.media.MediaStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Stream;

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
    @Mock
    private MediaStorageService mediaStorageService;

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
            // --- Caminhos Felizes ---
            new CreateReviewTestCase("Sucesso: Review padrão nota 5", 
                VALID_USER_ID, VALID_PRODUCT_ID, VALID_ORDER_ID, 5, "Excelente!", null, 
                OrderStatus.DELIVERED, true, true, false, null, null),
            
            new CreateReviewTestCase("Sucesso: Review com mídia", 
                VALID_USER_ID, VALID_PRODUCT_ID, VALID_ORDER_ID, 4, "Bom", 
                List.of(Map.of("url", "http://img.png", "type", "IMAGE")), 
                OrderStatus.PAID, true, true, false, null, null),

            new CreateReviewTestCase("Sucesso: Status SHIPPED permite review", 
                VALID_USER_ID, VALID_PRODUCT_ID, VALID_ORDER_ID, 5, "Chegando!", null, 
                OrderStatus.SHIPPED, true, true, false, null, null),

            new CreateReviewTestCase("Sucesso: Comentário no limite de 300 chars", 
                VALID_USER_ID, VALID_PRODUCT_ID, VALID_ORDER_ID, 5, "a".repeat(300), null, 
                OrderStatus.DELIVERED, true, true, false, null, null),

            // --- Limites e Truncamento ---
            new CreateReviewTestCase("Truncamento: Comentário com 301 chars deve truncar", 
                VALID_USER_ID, VALID_PRODUCT_ID, VALID_ORDER_ID, 5, "b".repeat(301), null, 
                OrderStatus.DELIVERED, true, true, false, null, null),

            // --- Falhas de Elegibilidade ---
            new CreateReviewTestCase("Erro: OrderId nulo", 
                VALID_USER_ID, VALID_PRODUCT_ID, null, 5, "Erro", null, 
                null, true, true, false, BusinessException.class, "ID do pedido é obrigatório"),

            new CreateReviewTestCase("Erro: Pedido não encontrado", 
                VALID_USER_ID, VALID_PRODUCT_ID, VALID_ORDER_ID, 5, "Erro", null, 
                null, true, true, false, BusinessException.class, "Pedido não encontrado"),

            new CreateReviewTestCase("Erro: Pedido pertence a outro usuário", 
                VALID_USER_ID, VALID_PRODUCT_ID, VALID_ORDER_ID, 5, "Erro", null, 
                OrderStatus.DELIVERED, false, true, false, BusinessException.class, "não pertence a você"),

            new CreateReviewTestCase("Erro: Status PENDING não permite review", 
                VALID_USER_ID, VALID_PRODUCT_ID, VALID_ORDER_ID, 5, "Erro", null, 
                OrderStatus.PENDING, true, true, false, BusinessException.class, "pagamento aprovado ou concluídos"),

            new CreateReviewTestCase("Erro: Status CANCELED não permite review", 
                VALID_USER_ID, VALID_PRODUCT_ID, VALID_ORDER_ID, 5, "Erro", null, 
                OrderStatus.CANCELED, true, true, false, BusinessException.class, "pagamento aprovado ou concluídos"),

            new CreateReviewTestCase("Erro: Produto não faz parte do pedido", 
                VALID_USER_ID, VALID_PRODUCT_ID, VALID_ORDER_ID, 5, "Erro", null, 
                OrderStatus.DELIVERED, true, false, false, BusinessException.class, "não faz parte deste pedido"),

            // --- Duplicidade ---
            new CreateReviewTestCase("Erro: Avaliação já existente para este pedido", 
                VALID_USER_ID, VALID_PRODUCT_ID, VALID_ORDER_ID, 5, "Erro", null, 
                OrderStatus.DELIVERED, true, true, true, BusinessException.class, "Você já avaliou este produto")
        );
    }

    @ParameterizedTest(name = "{index} => {0}")
    @MethodSource("createReviewScenarios")
    void createReview_Ddt(CreateReviewTestCase testCase) {
        // Arrange
        if (testCase.orderId() != null) {
            UUID orderUuid = UUID.fromString(testCase.orderId());
            if (testCase.expectedMessage() != null && testCase.expectedMessage().contains("não encontrado")) {
                when(orderRepository.findById(orderUuid)).thenReturn(Optional.empty());
            } else {
                OrderEntity orderEntity = new OrderEntity();
                orderEntity.setId(orderUuid);
                orderEntity.setStatus(testCase.orderStatus());
                
                com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity userEntity = new com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity();
                userEntity.setId(testCase.orderBelongsToUser() ? UUID.fromString(testCase.userId()) : UUID.randomUUID());
                orderEntity.setUser(userEntity);

                OrderItemEntity item = new OrderItemEntity();
                if (testCase.productInOrder()) {
                    ProductEntity p = new ProductEntity();
                    p.setId(UUID.fromString(testCase.productId()));
                    item.setProduct(p);
                } else {
                    ProductEntity p = new ProductEntity();
                    p.setId(UUID.randomUUID());
                    item.setProduct(p);
                }
                orderEntity.setItems(Set.of(item));
                
                when(orderRepository.findById(orderUuid)).thenReturn(Optional.of(orderEntity));
            }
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
            saved.setComment(testCase.comment().length() > 300 ? testCase.comment().substring(0, 300) : testCase.comment());
            saved.setStatus("PENDING");
            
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
            Exception ex = assertThrows(testCase.expectedException(), () -> 
                reviewService.createReview(testCase.userId(), testCase.productId(), testCase.orderId(), testCase.rating(), testCase.comment(), testCase.media())
            );
            assertTrue(ex.getMessage().contains(testCase.expectedMessage()), "Mensagem esperada: " + testCase.expectedMessage() + " mas foi: " + ex.getMessage());
        } else {
            Review result = reviewService.createReview(testCase.userId(), testCase.productId(), testCase.orderId(), testCase.rating(), testCase.comment(), testCase.media());
            assertNotNull(result);
            assertEquals(testCase.rating(), result.getRating());
            assertEquals(testCase.comment().length() > 300 ? 300 : testCase.comment().length(), result.getComment().length());
            verify(reviewRepository).save(any(ReviewEntity.class));
        }
    }

    @Test
    void getProductReviews_WithMedia_Success() {
        UUID pId = UUID.fromString(VALID_PRODUCT_ID);
        ReviewEntity e = createPopulatedEntity();
        
        com.atelie.ecommerce.infrastructure.persistence.review.ReviewMediaEntity m = new com.atelie.ecommerce.infrastructure.persistence.review.ReviewMediaEntity();
        m.setUrl("http://media.com/1.jpg");
        e.setMedia(List.of(m));
        
        when(reviewRepository.findByProductIdAndStatus(pId, "APPROVED")).thenReturn(List.of(e));
        
        List<Review> results = reviewService.getProductReviews(VALID_PRODUCT_ID);
        assertEquals(1, results.size());
        assertEquals(1, results.get(0).getMediaUrls().size());
        assertEquals("http://media.com/1.jpg", results.get(0).getMediaUrls().get(0));
    }

    @Test
    void getUserReviews_Success() {
        UUID uId = UUID.fromString(VALID_USER_ID);
        ReviewEntity e = createPopulatedEntity();
        when(reviewRepository.findByUserId(uId)).thenReturn(List.of(e));
        
        List<Review> results = reviewService.getUserReviews(VALID_USER_ID);
        assertEquals(1, results.size());
    }

    @Test
    void getPendingReviews_WithVariant_Success() {
        UUID uId = UUID.fromString(VALID_USER_ID);
        OrderEntity order = new OrderEntity();
        order.setId(UUID.randomUUID());
        order.setStatus(OrderStatus.DELIVERED);
        
        OrderItemEntity item = new OrderItemEntity();
        com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity variant = new com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity();
        variant.setId(UUID.randomUUID());
        ProductEntity product = new ProductEntity();
        product.setId(UUID.fromString(VALID_PRODUCT_ID));
        variant.setProduct(product);
        
        item.setVariant(variant);
        item.setProductName("Variant Product");
        order.setItems(Set.of(item));
        
        when(orderRepository.findByUserId(uId)).thenReturn(List.of(order));
        lenient().when(reviewRepository.existsByUserIdAndOrderIdAndProductId(any(), any(), any())).thenReturn(false);
        
        var results = reviewService.getPendingReviews(VALID_USER_ID);
        assertEquals(1, results.size());
        assertEquals(VALID_PRODUCT_ID, results.get(0).id());
    }

    @Test
    void approveReview_Success() {
        UUID rId = UUID.randomUUID();
        ReviewEntity e = createPopulatedEntity();
        when(reviewRepository.findById(rId)).thenReturn(Optional.of(e));
        
        reviewService.approveReview(rId.toString());
        assertEquals("APPROVED", e.getStatus());
        verify(reviewRepository).save(e);
    }

    @Test
    void replyReview_Success() {
        UUID rId = UUID.randomUUID();
        ReviewEntity e = createPopulatedEntity();
        when(reviewRepository.findById(rId)).thenReturn(Optional.of(e));
        
        reviewService.replyReview(rId.toString(), "Thanks!");
        assertEquals("Thanks!", e.getReply());
        assertEquals("APPROVED", e.getStatus());
    }

    @Test
    void deleteReview_WithMedia_Success() {
        UUID rId = UUID.randomUUID();
        ReviewEntity e = createPopulatedEntity();
        
        com.atelie.ecommerce.infrastructure.persistence.review.ReviewMediaEntity m = new com.atelie.ecommerce.infrastructure.persistence.review.ReviewMediaEntity();
        m.setUrl("http://to-delete.jpg");
        e.setMedia(List.of(m));
        
        when(reviewRepository.findById(rId)).thenReturn(Optional.of(e));
        
        reviewService.deleteReview(rId.toString());
        
        verify(mediaStorageService).delete("http://to-delete.jpg");
        verify(reviewRepository).delete(e);
    }

    @Test
    void getAllReviews_Filtering_Ddt() {
        // e1: PENDING, NO REPLY
        ReviewEntity e1 = createPopulatedEntity(); 
        e1.setStatus("PENDING"); 
        e1.setReply(null);
        
        // e2: APPROVED, HAS REPLY
        ReviewEntity e2 = createPopulatedEntity(); 
        e2.setStatus("APPROVED"); 
        e2.setReply("Hi");
        
        // e3: APPROVED, NO REPLY
        ReviewEntity e3 = createPopulatedEntity();
        e3.setStatus("APPROVED");
        e3.setReply("  "); // Blank
        
        when(reviewRepository.findAll()).thenReturn(List.of(e1, e2, e3));
        
        assertEquals(1, reviewService.getAllReviews("pending").size(), "Should find 1 pending");
        assertEquals(1, reviewService.getAllReviews("replied").size(), "Should find 1 replied");
        assertEquals(3, reviewService.getAllReviews("all").size(), "Should find all 3");
        assertEquals(3, reviewService.getAllReviews("unknown").size(), "Default should return all");
    }

    private ReviewEntity createPopulatedEntity() {
        ReviewEntity e = new ReviewEntity();
        e.setId(UUID.randomUUID());
        e.setRating(5);
        e.setStatus("APPROVED");
        
        com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity u = new com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity();
        u.setId(UUID.fromString(VALID_USER_ID));
        e.setUser(u);
        
        ProductEntity p = new ProductEntity();
        p.setId(UUID.fromString(VALID_PRODUCT_ID));
        e.setProduct(p);
        
        return e;
    }
}
