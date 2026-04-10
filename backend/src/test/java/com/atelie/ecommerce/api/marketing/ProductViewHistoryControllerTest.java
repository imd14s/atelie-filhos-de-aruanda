package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.application.dto.marketing.HistoryRequest;
import com.atelie.ecommerce.application.service.marketing.ProductViewHistoryService;
import com.atelie.ecommerce.api.catalog.product.mapper.ProductResponseMapper;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.TestConstants;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

/**
 * DDT Tests for ProductViewHistoryController - Product View History Management
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductViewHistoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductViewHistoryService historyService;

    @MockBean
    private ProductResponseMapper productMapper;

    private UserPrincipal customerPrincipal;
    private UserPrincipal adminPrincipal;

    @BeforeEach
    void setUp() {
        customerPrincipal = UserPrincipal.create(
            TestConstants.CUSTOMER_ID, "Customer User", "customer@test.com", "img.png",
            List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false
        );

        adminPrincipal = UserPrincipal.create(
            TestConstants.ADMIN_ID, "Admin User", "admin@test.com", "img.png",
            List.of(new SimpleGrantedAuthority("ROLE_ADMIN")), false
        );
    }

    private void mockAuthentication(UserPrincipal principal) {
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    static Stream<Arguments> historyListScenarios() {
        UUID productId1 = UUID.randomUUID();
        UUID productId2 = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        
        return Stream.of(
            Arguments.of("Happy Path - Multiple history records", 2),
            Arguments.of("Edge Case - Empty history", 0),
            Arguments.of("Happy Path - Single history record", 1)
        );
    }

    @Test
    @DisplayName("GET /api/history/my - Should return user history")
    void getMyHistory_ShouldReturnHistory() throws Exception {
        when(historyService.getFullHistoryByUserId(any(UUID.class), any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));

        mockMvc.perform(get("/api/history/my")
                .with(user(customerPrincipal)))
            .andExpect(status().isOk());

        verify(historyService, times(1)).getFullHistoryByUserId(eq(TestConstants.customerUuid()), any(Pageable.class));
    }

    @Test
    @DisplayName("POST /api/history - Should record view")
    void recordView_ShouldSucceed() throws Exception {
        UUID productId = TestConstants.productUuid();
        var record = new com.atelie.ecommerce.domain.marketing.ProductViewHistoryRecord(
            TestConstants.customerUuid(), productId, null, LocalDateTime.now()
        );
        
        when(historyService.recordViewWithProduct(any(UUID.class), any(UUID.class)))
            .thenReturn(record);

        mockMvc.perform(post("/api/history")
                .with(user(customerPrincipal))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":\"" + productId + "\"}"))
            .andExpect(status().isCreated());

        verify(historyService, times(1)).recordViewWithProduct(eq(TestConstants.customerUuid()), eq(productId));
    }

    @Test
    @DisplayName("DELETE /api/history/my - Should clear history")
    void clearHistory_ShouldSucceed() throws Exception {
        mockMvc.perform(delete("/api/history/my")
                .with(user(customerPrincipal)))
            .andExpect(status().isNoContent());

        verify(historyService, times(1)).clearHistory(eq(TestConstants.customerUuid()));
    }

    @Test
    @DisplayName("Security - GET /api/history/my - Should deny unauthenticated access")
    void getMyHistory_ShouldDenyUnauthenticatedAccess() throws Exception {
        clearAuthentication();

        mockMvc.perform(get("/api/history/my"))
            .andExpect(status().isUnauthorized());

        verify(historyService, never()).getFullHistoryByUserId(any(), any());
    }

    @Test
    @DisplayName("Security - POST /api/history - Should deny unauthenticated access")
    void recordView_ShouldDenyUnauthenticatedAccess() throws Exception {
        clearAuthentication();

        mockMvc.perform(post("/api/history")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":\"" + UUID.randomUUID() + "\"}"))
            .andExpect(status().isUnauthorized());

        verify(historyService, never()).recordViewWithProduct(any(), any());
    }

    @Test
    @DisplayName("Integration - Admin can also view history")
    void getMyHistory_AdminCanAccess() throws Exception {
        when(historyService.getFullHistoryByUserId(any(UUID.class), any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));

        mockMvc.perform(get("/api/history/my")
                .with(user(adminPrincipal)))
            .andExpect(status().isOk());
    }
}
