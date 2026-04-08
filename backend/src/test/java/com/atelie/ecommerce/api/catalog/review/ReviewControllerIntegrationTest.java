package com.atelie.ecommerce.api.catalog.review;

import com.atelie.ecommerce.application.dto.catalog.ReviewCreateRequest;
import com.atelie.ecommerce.application.dto.catalog.ReviewResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.application.service.review.ReviewService;
import com.atelie.ecommerce.domain.catalog.model.Review;
import com.atelie.ecommerce.api.catalog.mapper.ReviewMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class ReviewControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ReviewService reviewService;

    @MockBean
    private ProductService productService;

    @MockBean
    private ReviewMapper reviewMapper;

    private UserPrincipal createMockUser() {
        return new UserPrincipal(
                UUID.randomUUID().toString(),
                "Test User",
                "test@example.com",
                "password",
                "http://photo.url",
                true,
                List.of(),
                false,
                null, null, null, null, null
        );
    }

    @Test
    void createReview_ShouldReturn201() throws Exception {
        UserPrincipal userPrincipal = createMockUser();
        UUID productId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        ReviewCreateRequest request = new ReviewCreateRequest(
                productId,
                orderId,
                5,
                "Excellent product!",
                List.of()
        );

        when(reviewService.createReview(any(), eq(productId), eq(orderId), eq(5), eq("Excellent product!"), any(), any(), any()))
                .thenReturn(Review.builder().id(UUID.randomUUID()).productId(productId).build());

        mockMvc.perform(post("/api/catalog/reviews")
                .with(user(userPrincipal))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    @Test
    void getProductReviews_ShouldReturn200() throws Exception {
        UUID productId = UUID.randomUUID();
        PageRequest emptyPage = PageRequest.of(0, 10);
        when(reviewService.getProductReviews(eq(productId), any(Pageable.class))).thenReturn(Page.empty(emptyPage));

        mockMvc.perform(get("/api/catalog/reviews/product/" + productId)
                .param("page", "0")
                .param("size", "10"))
                .andExpect(status().isOk());
    }

    @Test
    void getMyPending_ShouldReturn200() throws Exception {
        UserPrincipal userPrincipal = createMockUser();
        when(reviewService.getPendingReviews(any())).thenReturn(List.of());

        mockMvc.perform(get("/api/catalog/reviews/me/pending")
                .with(user(userPrincipal)))
                .andExpect(status().isOk());
    }

    @Test
    void checkProductReviewed_ShouldReturn200() throws Exception {
        UserPrincipal userPrincipal = createMockUser();
        UUID orderId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        when(reviewService.isProductReviewed(any(), eq(orderId), eq(productId))).thenReturn(false);

        mockMvc.perform(get("/api/catalog/reviews/status")
                .with(user(userPrincipal))
                .param("orderId", orderId.toString())
                .param("productId", productId.toString()))
                .andExpect(status().isOk());
    }
}
