package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.application.dto.marketing.ProductSubscriptionResponse;
import com.atelie.ecommerce.application.dto.marketing.SubscriptionRequest;
import com.atelie.ecommerce.application.service.marketing.ProductSubscriptionService;
import com.atelie.ecommerce.domain.marketing.model.ProductSubscription;
import com.atelie.ecommerce.TestConstants;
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
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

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
 * DDT Tests for ProductSubscriptionController - Product Subscription Management
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductSubscriptionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductSubscriptionService subscriptionService;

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

    @Test
    @DisplayName("GET /api/product-subscriptions/my - Should return user subscriptions")
    void getMySubscriptions_ShouldReturnSubscriptions() throws Exception {
        when(subscriptionService.getMySubscriptions(any(UUID.class))).thenReturn(List.of());

        mockMvc.perform(get("/api/product-subscriptions/my")
                .with(user(customerPrincipal)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray());

        verify(subscriptionService, times(1)).getMySubscriptions(eq(TestConstants.customerUuid()));
    }

    static Stream<Arguments> createSubscriptionScenarios() {
        return Stream.of(
            Arguments.of("Happy Path - 30 day frequency", 30),
            Arguments.of("Happy Path - 60 day frequency", 60),
            Arguments.of("Edge Case - 7 day frequency", 7)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("createSubscriptionScenarios")
    @DisplayName("POST /api/product-subscriptions - DDT scenarios")
    void createSubscription_ShouldSucceed(String description, int frequencyDays) throws Exception {
        UUID productId = UUID.randomUUID();

        ProductSubscription subscription = mock(ProductSubscription.class);
        when(subscription.getId()).thenReturn(UUID.randomUUID());
        when(subscription.getProductId()).thenReturn(productId);
        when(subscription.getUserId()).thenReturn(TestConstants.customerUuid());
        when(subscription.getFrequencyDays()).thenReturn(frequencyDays);
        when(subscription.getStatus()).thenReturn("ACTIVE");

        when(subscriptionService.createSubscription(eq(TestConstants.customerUuid()), eq(productId), eq(frequencyDays)))
            .thenReturn(subscription);

        mockMvc.perform(post("/api/product-subscriptions")
                .with(user(customerPrincipal))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":\"" + productId + "\",\"frequencyDays\":" + frequencyDays + "}"))
            .andExpect(status().isCreated());

        verify(subscriptionService, times(1)).createSubscription(eq(TestConstants.customerUuid()), eq(productId), eq(frequencyDays));
    }

    static Stream<Arguments> updateStatusScenarios() {
        return Stream.of(
            Arguments.of("Happy Path - Activate subscription", "ACTIVE", true),
            Arguments.of("Happy Path - Pause subscription", "PAUSED", false),
            Arguments.of("Happy Path - Cancel subscription", "CANCELLED", false)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("updateStatusScenarios")
    @DisplayName("PATCH /api/product-subscriptions/{id}/status - DDT scenarios")
    void updateStatus_ShouldSucceed(String description, String status, boolean isAdmin) throws Exception {
        UserPrincipal principal = isAdmin ? adminPrincipal : customerPrincipal;
        UUID subscriptionId = UUID.randomUUID();

        ProductSubscription subscription = mock(ProductSubscription.class);
        when(subscription.getId()).thenReturn(subscriptionId);
        when(subscription.getStatus()).thenReturn(status);

        when(subscriptionService.updateStatus(any(UUID.class), eq(subscriptionId), eq(status), any(Boolean.class)))
            .thenReturn(subscription);

        mockMvc.perform(patch("/api/product-subscriptions/{id}/status", subscriptionId)
                .with(user(principal))
                .param("status", status))
            .andExpect(status().isOk());

        verify(subscriptionService, times(1)).updateStatus(eq(isAdmin ? TestConstants.adminUuid() : TestConstants.customerUuid()), eq(subscriptionId), eq(status), any(Boolean.class));
    }

    @Test
    @DisplayName("Security - GET /api/product-subscriptions/my - Should deny unauthenticated access")
    void getMySubscriptions_ShouldDenyUnauthenticatedAccess() throws Exception {
        clearAuthentication();

        mockMvc.perform(get("/api/product-subscriptions/my"))
            .andExpect(status().isUnauthorized());

        verify(subscriptionService, never()).getMySubscriptions(any());
    }

    @Test
    @DisplayName("Security - POST /api/product-subscriptions - Should deny unauthenticated access")
    void createSubscription_ShouldDenyUnauthenticatedAccess() throws Exception {
        clearAuthentication();

        mockMvc.perform(post("/api/product-subscriptions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":\"" + UUID.randomUUID() + "\",\"frequencyDays\":30}"))
            .andExpect(status().isUnauthorized());

        verify(subscriptionService, never()).createSubscription(any(), any(), anyInt());
    }
}
