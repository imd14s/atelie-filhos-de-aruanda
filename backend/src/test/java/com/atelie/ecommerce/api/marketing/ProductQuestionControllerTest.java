package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.application.dto.marketing.ProductQuestionRequest;
import com.atelie.ecommerce.application.dto.marketing.ProductQuestionResponse;
import com.atelie.ecommerce.api.marketing.mapper.ProductQuestionMapper;
import com.atelie.ecommerce.application.service.marketing.ProductQuestionService;
import com.atelie.ecommerce.domain.marketing.model.ProductQuestion;
import com.atelie.ecommerce.application.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.*;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * DDT Tests for ProductQuestionController - Product Questions Management
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductQuestionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductQuestionService questionService;

    @MockBean
    private ProductQuestionMapper mapper;

    private UserPrincipal customerPrincipal;

    @BeforeEach
    void setUp() {
        customerPrincipal = UserPrincipal.create(
            "customer-id", "Customer User", "customer@test.com", "img.png",
            List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false
        );
    }

    private void mockAuthentication(UserPrincipal principal) {
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("GET /api/questions - Should return user questions")
    void getMyQuestions_ShouldReturnQuestions() throws Exception {
        mockAuthentication(customerPrincipal);

        when(questionService.findByUserId(any(UUID.class), any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get("/api/questions"))
            .andExpect(status().isOk());

        verify(questionService, times(1)).findByUserId(any(UUID.class), any(Pageable.class));
    }

    @Test
    @DisplayName("GET /api/questions/product/{productId} - Should return product questions (public)")
    void getProductQuestions_ShouldBePublic() throws Exception {
        UUID productId = UUID.randomUUID();

        when(questionService.findByProductId(eq(productId), any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get("/api/questions/product/{productId}", productId))
            .andExpect(status().isOk());

        verify(questionService, times(1)).findByProductId(eq(productId), any(Pageable.class));
    }

    static Stream<Arguments> askQuestionScenarios() {
        return Stream.of(
            Arguments.of("Happy Path - Valid question", "Este produto tem garantia?"),
            Arguments.of("Edge Case - Short question", "Disponível?"),
            Arguments.of("Happy Path - Detailed question", "Qual é a composição do material e se pode ser lavado na máquina?")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("askQuestionScenarios")
    @DisplayName("POST /api/questions - DDT scenarios")
    void askQuestion_ShouldSucceed(String description, String question) throws Exception {
        mockAuthentication(customerPrincipal);
        UUID productId = UUID.randomUUID();

        ProductQuestion pq = mock(ProductQuestion.class);
        when(pq.getId()).thenReturn(UUID.randomUUID());
        when(pq.getProductId()).thenReturn(productId);
        when(pq.getUserId()).thenReturn(UUID.fromString("customer-id"));
        when(pq.getQuestion()).thenReturn(question);
        when(pq.getCreatedAt()).thenReturn(LocalDateTime.now());

        ProductQuestionResponse response = new ProductQuestionResponse(
            UUID.randomUUID(), productId, UUID.fromString("customer-id"), "Customer", question, null, "PENDING", LocalDateTime.now(), null
        );

        when(questionService.askQuestion(eq(productId), any(UUID.class), eq(question))).thenReturn(pq);
        when(mapper.toResponse(pq)).thenReturn(response);

        mockMvc.perform(post("/api/questions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":\"" + productId + "\",\"question\":\"" + question + "\"}"))
            .andExpect(status().isCreated());

        verify(questionService, times(1)).askQuestion(eq(productId), any(UUID.class), eq(question));
    }

    @Test
    @DisplayName("Security - GET /api/questions - Should deny unauthenticated access")
    void getMyQuestions_ShouldDenyUnauthenticatedAccess() throws Exception {
        clearAuthentication();

        mockMvc.perform(get("/api/questions"))
            .andExpect(status().isUnauthorized());

        verify(questionService, never()).findByUserId(any(), any());
    }

    @Test
    @DisplayName("Security - POST /api/questions - Should deny unauthenticated access")
    void askQuestion_ShouldDenyUnauthenticatedAccess() throws Exception {
        clearAuthentication();

        mockMvc.perform(post("/api/questions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":\"" + UUID.randomUUID() + "\",\"question\":\"Test?\"}"))
            .andExpect(status().isUnauthorized());

        verify(questionService, never()).askQuestion(any(), any(), any());
    }

    @Test
    @DisplayName("Integration - Product questions endpoint accessible without authentication")
    void getProductQuestions_NoAuthRequired() throws Exception {
        clearAuthentication();
        UUID productId = UUID.randomUUID();

        when(questionService.findByProductId(eq(productId), any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get("/api/questions/product/{productId}", productId))
            .andExpect(status().isOk());
    }
}
