package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.domain.marketing.model.ProductQuestion;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductQuestionRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.ProductQuestionEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.api.common.exception.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductQuestionServiceTest {

    @Mock
    private JpaProductQuestionRepository questionRepository;

    @Mock
    private JpaProductRepository productRepository;

    @Mock
    private JpaUserRepository userRepository;

    @InjectMocks
    private ProductQuestionService questionService;

    private static final String VALID_PRODUCT_ID = "00000000-0000-0000-0000-000000000001";
    private static final String VALID_USER_ID = "00000000-0000-0000-0000-000000000002";

    @Test
    void findByUserId_Success() {
        UUID uId = UUID.fromString(VALID_USER_ID);
        ProductQuestionEntity entity = createEntity();
        when(questionRepository.findByUserId(uId)).thenReturn(List.of(entity));

        List<ProductQuestion> results = questionService.findByUserId(uId);

        assertEquals(1, results.size());
        assertEquals("Questão teste?", results.get(0).getQuestion());
    }

    @Test
    void findByUserId_WithOrphanedQuestion_Success() {
        UUID uId = UUID.fromString(VALID_USER_ID);
        // Entity without product/user for branch coverage in toDomain
        ProductQuestionEntity entity = ProductQuestionEntity.builder()
                .id(UUID.randomUUID())
                .question("Orphaned?")
                .build();
        
        when(questionRepository.findByUserId(uId)).thenReturn(List.of(entity));

        List<ProductQuestion> results = questionService.findByUserId(uId);

        assertEquals(1, results.size());
        assertNull(results.get(0).getProductId());
        assertNull(results.get(0).getUserId());
        assertNull(results.get(0).getUserName());
    }

    @Test
    void findByProductId_Success() {
        UUID pId = UUID.fromString(VALID_PRODUCT_ID);
        ProductQuestionEntity entity = createEntity();
        when(questionRepository.findByProductId(pId)).thenReturn(List.of(entity));

        List<ProductQuestion> results = questionService.findByProductId(pId);

        assertEquals(1, results.size());
        assertEquals(pId, results.get(0).getProductId());
    }

    @ParameterizedTest
    @MethodSource("askQuestionScenarios")
    void askQuestion_Ddt(AskQuestionTestCase testCase) {
        UUID pId = UUID.fromString(VALID_PRODUCT_ID);
        UUID uId = UUID.fromString(VALID_USER_ID);

        if (testCase.productExists) {
            ProductEntity product = mock(ProductEntity.class);
            lenient().when(product.getId()).thenReturn(pId);
            when(productRepository.findById(pId)).thenReturn(Optional.of(product));
        } else {
            when(productRepository.findById(pId)).thenReturn(Optional.empty());
        }

        if (testCase.productExists) {
            if (testCase.userExists) {
                UserEntity user = mock(UserEntity.class);
                lenient().when(user.getId()).thenReturn(uId);
                lenient().when(user.getName()).thenReturn("User Test");
                when(userRepository.findById(uId)).thenReturn(Optional.of(user));
                
                ProductQuestionEntity saved = createEntity();
                lenient().when(questionRepository.save(any(ProductQuestionEntity.class))).thenReturn(saved);
            } else {
                when(userRepository.findById(uId)).thenReturn(Optional.empty());
            }
        }

        if (testCase.expectedError != null) {
            Exception ex = assertThrows(testCase.expectedError, () -> 
                questionService.askQuestion(pId, uId, testCase.questionText)
            );
            assertEquals(testCase.errorMessage, ex.getMessage());
        } else {
            ProductQuestion result = questionService.askQuestion(pId, uId, testCase.questionText);
            assertNotNull(result);
            assertEquals(testCase.questionText, result.getQuestion());
            verify(questionRepository, times(1)).save(any());
        }
    }

    private static Stream<AskQuestionTestCase> askQuestionScenarios() {
        return Stream.of(
            new AskQuestionTestCase(
                "Questão válida", 
                true, true, "Questão teste?", 
                null, null
            ),
            new AskQuestionTestCase(
                "Produto não encontrado", 
                false, true, "Questão teste?", 
                NotFoundException.class, "Product not found"
            ),
            new AskQuestionTestCase(
                "Usuário não encontrado", 
                true, false, "Questão teste?", 
                NotFoundException.class, "User not found"
            )
        );
    }

    private ProductQuestionEntity createEntity() {
        ProductEntity product = mock(ProductEntity.class);
        when(product.getId()).thenReturn(UUID.fromString(VALID_PRODUCT_ID));
        
        UserEntity user = mock(UserEntity.class);
        when(user.getId()).thenReturn(UUID.fromString(VALID_USER_ID));
        when(user.getName()).thenReturn("User Test");

        return ProductQuestionEntity.builder()
                .id(UUID.randomUUID())
                .product(product)
                .user(user)
                .question("Questão teste?")
                .status("PENDING")
                .createdAt(LocalDateTime.now())
                .build();
    }

    private static <T> org.mockito.stubbing.Answer<T> returns(T value) {
        return invocation -> value;
    }

    record AskQuestionTestCase(
        String name,
        boolean productExists,
        boolean userExists,
        String questionText,
        Class<? extends Exception> expectedError,
        String errorMessage
    ) {}
}
