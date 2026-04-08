package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.application.dto.admin.ReviewReplyRequest;
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.application.service.review.ReviewService;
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
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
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
        PageRequest emptyPage = PageRequest.of(0, 10);
        when(reviewService.getAllReviewsPaginated(any(Pageable.class))).thenReturn(Page.empty(emptyPage));

        mockMvc.perform(get("/api/admin/reviews"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void approveReview_ShouldReturn204() throws Exception {
        UUID reviewId = UUID.randomUUID();
        doNothing().when(reviewService).approveReview(reviewId);

        mockMvc.perform(patch("/api/admin/reviews/" + reviewId + "/status")
                .with(csrf()))
                .andExpect(status().isNoContent());

        verify(reviewService).approveReview(reviewId);
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void replyReview_ShouldReturn204() throws Exception {
        UUID reviewId = UUID.randomUUID();
        String reply = "Thank you for your feedback!";
        ReviewReplyRequest request = new ReviewReplyRequest(reply);
        
        doNothing().when(reviewService).replyReview(eq(reviewId), anyString());

        mockMvc.perform(post("/api/admin/reviews/" + reviewId + "/replies")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
                .with(csrf()))
                .andExpect(status().isNoContent());

        verify(reviewService).replyReview(eq(reviewId), eq(reply));
    }

    @Test
    @WithMockUser(username = "user", roles = {"USER"})
    void approveReview_ForbiddenForUser() throws Exception {
        mockMvc.perform(patch("/api/admin/reviews/" + UUID.randomUUID() + "/status")
                .with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void deleteReview_ShouldReturn204() throws Exception {
        UUID reviewId = UUID.randomUUID();
        doNothing().when(reviewService).deleteReview(reviewId);

        mockMvc.perform(delete("/api/admin/reviews/" + reviewId)
                .with(csrf()))
                .andExpect(status().isNoContent());

        verify(reviewService).deleteReview(reviewId);
    }
}
