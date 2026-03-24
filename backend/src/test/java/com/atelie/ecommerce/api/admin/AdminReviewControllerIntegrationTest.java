package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.application.service.review.ReviewService;
import com.atelie.ecommerce.domain.catalog.model.Review;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class AdminReviewControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ReviewService reviewService;

    @MockBean
    private ProductService productService;

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void getAllReviews_ShouldReturn200() throws Exception {
        when(reviewService.getAllReviews(null)).thenReturn(List.of());

        mockMvc.perform(get("/api/admin/reviews"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void approveReview_ShouldReturn200() throws Exception {
        String reviewId = UUID.randomUUID().toString();
        doNothing().when(reviewService).approveReview(reviewId);

        mockMvc.perform(put("/api/admin/reviews/" + reviewId + "/approve"))
                .andExpect(status().isOk());

        verify(reviewService).approveReview(reviewId);
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void replyReview_ShouldReturn200() throws Exception {
        String reviewId = UUID.randomUUID().toString();
        String reply = "Nice!";
        doNothing().when(reviewService).replyReview(eq(reviewId), anyString());

        mockMvc.perform(put("/api/admin/reviews/" + reviewId + "/reply")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("reply", reply))))
                .andExpect(status().isOk());

        verify(reviewService).replyReview(reviewId, reply);
    }

    @Test
    @WithMockUser(username = "user", roles = {"USER"})
    void approveReview_ForbiddenForUser() throws Exception {
        mockMvc.perform(put("/api/admin/reviews/1/approve"))
                .andExpect(status().isForbidden());
    }
}
