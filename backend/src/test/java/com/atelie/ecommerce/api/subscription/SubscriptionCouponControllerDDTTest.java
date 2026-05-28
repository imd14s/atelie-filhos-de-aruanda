package com.atelie.ecommerce.api.subscription;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.subscription.SubscriptionCouponService;
import com.atelie.ecommerce.application.service.subscription.SubscriptionCouponService.CouponValidationResult;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionCouponEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * DDT tests for SubscriptionCouponController.
 * Covers happy path (CF), boundary conditions (BC), error flow (FE),
 * security access (SA), and security injection (SI).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("SubscriptionCouponController - DDT Coverage Tests")
class SubscriptionCouponControllerDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private SubscriptionCouponService couponService;

    @MockBean
    private JpaSubscriptionRepository subscriptionRepository;


    private static final UUID USER_ID = UUID.randomUUID();
    private static final UUID OTHER_USER_ID = UUID.randomUUID();
    private static final UUID SUBSCRIPTION_ID = UUID.randomUUID();

    private SubscriptionEntity subscriptionEntity;
    private UserEntity ownerUser;

    /**
     * Sets up common mocks for subscription ownership verification.
     * Creates a subscription entity owned by USER_ID so that
     * verifySubscriptionOwnership passes for the authenticated user.
     */
    @BeforeEach
    void setUp() {
        ownerUser = mock(UserEntity.class);
        when(ownerUser.getId()).thenReturn(USER_ID);

        subscriptionEntity = mock(SubscriptionEntity.class);
        when(subscriptionEntity.getUser()).thenReturn(ownerUser);
        when(subscriptionRepository.findById(SUBSCRIPTION_ID)).thenReturn(Optional.of(subscriptionEntity));

        mockAuthentication(USER_ID, "Test User", "user@test.com", "CUSTOMER");
    }

    private void mockAuthentication(UUID userId, String name, String email, String roleName) {
        UserPrincipal principal = UserPrincipal.create(userId.toString(), name, email, 
            null, 
            List.of(new SimpleGrantedAuthority("ROLE_" + roleName.toUpperCase())), false);
        
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    // ============== Caminho Feliz (CF) ==============

    /**
     * Tests GET /api/subscriptions/{subscriptionId}/coupons returns 200 with list.
     * Expects a JSON array of coupons when the subscription has active coupons.
     * Returns 200 OK with coupon list in response body.
     */
    @Test
    @WithMockUser(username = "user@test.com", authorities = {"ROLE_CUSTOMER"})
    @DisplayName("[CF] GET /api/subscriptions/{subscriptionId}/coupons - returns 200 with coupon list")
    void getCoupons_ShouldReturn200WithCouponList_WhenSubscriptionHasCoupons() throws Exception {
        SubscriptionCouponEntity coupon = SubscriptionCouponEntity.builder()
                .code("AFDA-TEST1234")
                .discountPercentage(BigDecimal.TEN)
                .discountFixed(BigDecimal.ZERO)
                .expiresAt(LocalDateTime.now().plusDays(30))
                .usageCount(0)
                .maxUsageCount(1)
                .active(true)
                .usedAt(null)
                .build();

        when(couponService.getCouponsBySubscription(SUBSCRIPTION_ID)).thenReturn(List.of(coupon));

        mockMvc.perform(get("/api/subscriptions/{subscriptionId}/coupons", SUBSCRIPTION_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].code").value("AFDA-TEST1234"))
                .andExpect(jsonPath("$[0].discountPercentage").value(10))
                .andExpect(jsonPath("$[0].active").value(true));
    }

    /**
     * Tests POST /api/subscriptions/{subscriptionId}/coupons/validate returns 200 with valid coupon.
     * Expects the service to return a valid CouponValidationResult.
     * Returns 200 OK with valid=true and discount information.
     */
    @Test
    @WithMockUser(username = "user@test.com", authorities = {"ROLE_CUSTOMER"})
    @DisplayName("[CF] POST /api/subscriptions/{subscriptionId}/coupons/validate - returns 200 with valid coupon")
    void validateCoupon_ShouldReturn200WithValidCoupon_WhenCouponIsValid() throws Exception {
        CouponValidationResult result = new CouponValidationResult(true, "Cupom válido",
                BigDecimal.TEN, BigDecimal.ZERO);
        when(couponService.validateCoupon("AFDA-VALID123", SUBSCRIPTION_ID)).thenReturn(result);

        String requestBody = """
                { "code": "AFDA-VALID123" }
                """;

        mockMvc.perform(post("/api/subscriptions/{subscriptionId}/coupons/validate", SUBSCRIPTION_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.message").value("Cupom válido"))
                .andExpect(jsonPath("$.discountPercentage").value(10));
    }

    // ============== Boundary Conditions (BC) ==============

    /**
     * Tests POST validate with expired coupon returns 200 but valid=false.
     * Expects the service to return an invalid result when the coupon is expired.
     * Returns 200 OK with valid=false and expiration message.
     */
    @Test
    @WithMockUser(username = "user@test.com", authorities = {"ROLE_CUSTOMER"})
    @DisplayName("[BC] POST /api/subscriptions/{subscriptionId}/coupons/validate - expired coupon returns valid=false")
    void validateCoupon_ShouldReturnValidFalse_WhenCouponIsExpired() throws Exception {
        CouponValidationResult result = new CouponValidationResult(false, "Cupom expirado em 2025-01-01",
                null, null);
        when(couponService.validateCoupon("AFDA-EXPIRED1", SUBSCRIPTION_ID)).thenReturn(result);

        String requestBody = """
                { "code": "AFDA-EXPIRED1" }
                """;

        mockMvc.perform(post("/api/subscriptions/{subscriptionId}/coupons/validate", SUBSCRIPTION_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.message").value("Cupom expirado em 2025-01-01"));
    }

    /**
     * Tests POST validate with max usage reached returns 200 but valid=false.
     * Expects the service to return an invalid result when usage limit is reached.
     * Returns 200 OK with valid=false and usage limit message.
     */
    @Test
    @WithMockUser(username = "user@test.com", authorities = {"ROLE_CUSTOMER"})
    @DisplayName("[BC] POST /api/subscriptions/{subscriptionId}/coupons/validate - max usage reached returns valid=false")
    void validateCoupon_ShouldReturnValidFalse_WhenMaxUsageReached() throws Exception {
        CouponValidationResult result = new CouponValidationResult(false, "Cupom já foi utilizado",
                null, null);
        when(couponService.validateCoupon("AFDA-MAXUSED1", SUBSCRIPTION_ID)).thenReturn(result);

        String requestBody = """
                { "code": "AFDA-MAXUSED1" }
                """;

        mockMvc.perform(post("/api/subscriptions/{subscriptionId}/coupons/validate", SUBSCRIPTION_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.message").value("Cupom já foi utilizado"));
    }

    // ============== Fluxo de Erro (FE) ==============

    /**
     * Tests GET coupons with non-existent subscriptionId returns 404.
     * Expects NotFoundException when the subscription does not exist in the repository.
     * Returns 404 Not Found.
     */
    @Test
    @WithMockUser(username = "user@test.com", authorities = {"ROLE_CUSTOMER"})
    @DisplayName("[FE] GET /api/subscriptions/{subscriptionId}/coupons - non-existent subscription returns 404")
    void getCoupons_ShouldReturn404_WhenSubscriptionDoesNotExist() throws Exception {
        UUID nonExistentId = UUID.randomUUID();
        when(subscriptionRepository.findById(nonExistentId)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/subscriptions/{subscriptionId}/coupons", nonExistentId))
                .andExpect(status().isNotFound());
    }

    /**
     * Tests POST validate with non-existent coupon code returns 200 but valid=false.
     * Expects the service to return CouponValidationResult with valid=false and
     * message "Cupom não encontrado nesta assinatura".
     * Returns 200 OK with valid=false.
     */
    @Test
    @WithMockUser(username = "user@test.com", authorities = {"ROLE_CUSTOMER"})
    @DisplayName("[FE] POST /api/subscriptions/{subscriptionId}/coupons/validate - non-existent coupon returns valid=false")
    void validateCoupon_ShouldReturnValidFalse_WhenCouponCodeNotFound() throws Exception {
        CouponValidationResult result = new CouponValidationResult(false,
                "Cupom não encontrado nesta assinatura", null, null);
        when(couponService.validateCoupon("AFDA-NONEXIST", SUBSCRIPTION_ID)).thenReturn(result);

        String requestBody = """
                { "code": "AFDA-NONEXIST" }
                """;

        mockMvc.perform(post("/api/subscriptions/{subscriptionId}/coupons/validate", SUBSCRIPTION_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.message").value("Cupom não encontrado nesta assinatura"));
    }

    /**
     * Tests POST use coupon with already used coupon returns 400.
     * Expects the service to return false when the coupon has already been used.
     * Returns 400 Bad Request with success=false.
     */
    @Test
    @WithMockUser(username = "user@test.com", authorities = {"ROLE_CUSTOMER"})
    @DisplayName("[FE] POST /api/subscriptions/{subscriptionId}/coupons/{code}/use - already used coupon returns 400")
    void useCoupon_ShouldReturn400_WhenCouponAlreadyUsed() throws Exception {
        when(couponService.useCoupon("AFDA-ALREADY1", SUBSCRIPTION_ID)).thenReturn(false);

        mockMvc.perform(post("/api/subscriptions/{subscriptionId}/coupons/{code}/use",
                SUBSCRIPTION_ID, "AFDA-ALREADY1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Falha ao utilizar cupom"));
    }

    // ============== Segurança - Controle de Acesso (SA) ==============

    /**
     * Tests GET coupons without authentication returns 401 or 403.
     * Expects the @PreAuthorize("isAuthenticated()") to block unauthenticated requests.
     * Returns 4xx client error (401 or 403).
     */
    @Test
    @DisplayName("[SA] GET /api/subscriptions/{subscriptionId}/coupons - unauthenticated request returns 401 ou 403")
    void getCoupons_ShouldReturnClientError_WhenNotAuthenticated() throws Exception {
        mockMvc.perform(get("/api/subscriptions/{subscriptionId}/coupons", SUBSCRIPTION_ID).with(anonymous()))
                .andExpect(status().is4xxClientError());
    }

    /**
     * Tests GET coupons when user tries to access another user's subscription returns 403.
     * Expects ForbiddenException when the subscription owner does not match the authenticated user.
     * Returns 403 Forbidden.
     */
    @Test
    @WithMockUser(username = "other@test.com", authorities = {"ROLE_CUSTOMER"})
    @DisplayName("[SA] GET /api/subscriptions/{subscriptionId}/coupons - access to another user's subscription returns 403")
    void getCoupons_ShouldReturn403_WhenUserAccessesAnotherUsersSubscription() throws Exception {
        UserEntity otherUser = mock(UserEntity.class);
        when(otherUser.getId()).thenReturn(OTHER_USER_ID);
        when(subscriptionEntity.getUser()).thenReturn(otherUser);

        mockMvc.perform(get("/api/subscriptions/{subscriptionId}/coupons", SUBSCRIPTION_ID))
                .andExpect(status().isForbidden());
    }

    // ============== Segurança - Injeção (SI) ==============

    /**
     * Tests POST validate with SQL Injection in coupon code returns 200 but valid=false.
     * Expects the service to treat the injection string as a normal code that is not found.
     * Returns 200 OK with valid=false since no coupon matches the injection string.
     */
    @Test
    @WithMockUser(username = "user@test.com", authorities = {"ROLE_CUSTOMER"})
    @DisplayName("[SI] POST /api/subscriptions/{subscriptionId}/coupons/validate - SQL Injection in code returns valid=false")
    void validateCoupon_ShouldReturnValidFalse_WhenCodeContainsSQLInjection() throws Exception {
        CouponValidationResult result = new CouponValidationResult(false,
                "Cupom não encontrado nesta assinatura", null, null);
        when(couponService.validateCoupon("' OR '1'='1", SUBSCRIPTION_ID)).thenReturn(result);

        String requestBody = """
                { "code": "' OR '1'='1" }
                """;

        mockMvc.perform(post("/api/subscriptions/{subscriptionId}/coupons/validate", SUBSCRIPTION_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.message").value("Cupom não encontrado nesta assinatura"));
    }
}
