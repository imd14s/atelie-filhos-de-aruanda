package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.application.service.admin.AdminDashboardService;
import com.atelie.ecommerce.application.service.admin.dto.AdminSummaryData;
import com.atelie.ecommerce.application.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.Arguments;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * DDT Tests for AdminController - Admin Dashboard and Tenant Management
 * 
 * Coverage:
 * - [Happy Path] Admin summary retrieval with valid authentication
 * - [Happy Path] Tenants list (returns empty for now)
 * - [Security] Unauthorized access without ADMIN role
 * - [Security] Unauthenticated access blocked
 * - [Edge Case] Summary with zero values
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AdminDashboardService dashboardService;

    private UserPrincipal adminPrincipal;
    private UserPrincipal customerPrincipal;

    @BeforeEach
    void setUp() {
        adminPrincipal = UserPrincipal.create(
            "admin-id",
            "Admin User",
            "admin@test.com",
            "img.png",
            List.of(new SimpleGrantedAuthority("ROLE_ADMIN")),
            false
        );

        customerPrincipal = UserPrincipal.create(
            "customer-id",
            "Customer User",
            "customer@test.com",
            "img.png",
            List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")),
            false
        );
    }

    private void mockAuthentication(UserPrincipal principal) {
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    /**
     * DDT Test Data: Admin Summary Scenarios
     * 
     * @return Stream of test arguments with description, summaryData, expectedValues
     */
    static Stream<Arguments> adminSummaryScenarios() {
        return Stream.of(
            Arguments.of(
                "Happy Path - Standard summary with data",
                new AdminSummaryData(
                    BigDecimal.valueOf(15000.50),
                    12L,
                    5L,
                    150L
                ),
                new ExpectedSummary(15000.50, 12, 5, 150)
            ),
            Arguments.of(
                "Edge Case - Zero values",
                new AdminSummaryData(
                    BigDecimal.ZERO,
                    0L,
                    0L,
                    0L
                ),
                new ExpectedSummary(0.0, 0, 0, 0)
            ),
            Arguments.of(
                "Edge Case - Large numbers",
                new AdminSummaryData(
                    BigDecimal.valueOf(999999.99),
                    10000L,
                    500L,
                    99999L
                ),
                new ExpectedSummary(999999.99, 10000, 500, 99999)
            )
        );
    }

    private record ExpectedSummary(double totalSales, int pendingOrders, int activeTenants, int totalUsers) {}

    @ParameterizedTest(name = "{0}")
    @MethodSource("adminSummaryScenarios")
    @DisplayName("GET /api/admin/summary - DDT scenarios")
    void getSummary_ShouldReturnCorrectData(
            String description,
            AdminSummaryData mockData,
            ExpectedSummary expected
    ) throws Exception {
        mockAuthentication(adminPrincipal);
        when(dashboardService.getSummary()).thenReturn(mockData);

        mockMvc.perform(get("/api/admin/summary"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalSales").value(expected.totalSales()))
            .andExpect(jsonPath("$.pendingOrders").value(expected.pendingOrders()))
            .andExpect(jsonPath("$.activeTenants").value(expected.activeTenants()))
            .andExpect(jsonPath("$.totalUsers").value(expected.totalUsers()));

        verify(dashboardService, times(1)).getSummary();
    }

    @Test
    @DisplayName("GET /api/admin/tenants - Should return empty list")
    void getTenants_ShouldReturnEmptyList() throws Exception {
        mockAuthentication(adminPrincipal);

        mockMvc.perform(get("/api/admin/tenants"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    @DisplayName("Security - GET /api/admin/summary - Should deny access without ADMIN role")
    void getSummary_ShouldDenyAccessForCustomer() throws Exception {
        mockAuthentication(customerPrincipal);

        mockMvc.perform(get("/api/admin/summary"))
            .andExpect(status().isForbidden());

        verify(dashboardService, never()).getSummary();
    }

    @Test
    @DisplayName("Security - GET /api/admin/summary - Should deny unauthenticated access")
    void getSummary_ShouldDenyUnauthenticatedAccess() throws Exception {
        clearAuthentication();

        mockMvc.perform(get("/api/admin/summary"))
            .andExpect(status().isUnauthorized());

        verify(dashboardService, never()).getSummary();
    }

    @Test
    @DisplayName("Security - GET /api/admin/tenants - Should deny access without ADMIN role")
    void getTenants_ShouldDenyAccessForCustomer() throws Exception {
        mockAuthentication(customerPrincipal);

        mockMvc.perform(get("/api/admin/tenants"))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Integration - Dashboard service is called exactly once per request")
    void getSummary_ShouldCallServiceOnce() throws Exception {
        mockAuthentication(adminPrincipal);
        when(dashboardService.getSummary()).thenReturn(
            new AdminSummaryData(BigDecimal.TEN, 1L, 1L, 1L)
        );

        mockMvc.perform(get("/api/admin/summary"));

        verify(dashboardService, times(1)).getSummary();
    }
}
