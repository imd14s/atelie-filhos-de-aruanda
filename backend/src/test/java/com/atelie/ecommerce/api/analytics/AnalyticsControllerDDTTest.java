package com.atelie.ecommerce.api.analytics;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.atelie.ecommerce.application.service.analytics.AnalyticsService;
import com.atelie.ecommerce.domain.analytics.model.DashboardMetricsResponse;
import com.atelie.ecommerce.domain.analytics.model.DashboardMetricsResponse.SalesByDate;
import com.atelie.ecommerce.domain.analytics.model.DashboardMetricsResponse.TopProduct;
import com.atelie.ecommerce.domain.analytics.model.FunnelMetricsResponse;

/**
 * DDT Test for AnalyticsController - Security and Boundary focused.
 * 
 * [CF] Caminho Feliz: Normal analytics access scenarios
 * [BC] Boundary: Edge cases with periods and empty data
 * [FE] Falha Dominio: Invalid query parameters
 * [SA] Security Access: Authorization tests for ADMIN only access
 * [SD] Security Data: PII and sensitive data exposure prevention
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("[DDT] AnalyticsController - Data Driven Tests")
class AnalyticsControllerDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AnalyticsService analyticsService;

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[CF] Get dashboard metrics should return analytics data")
    void getDashboardMetrics_ValidRequest_ShouldReturnMetrics() throws Exception {
        DashboardMetricsResponse mockResponse = new DashboardMetricsResponse(
                BigDecimal.valueOf(50000.00), 150L, BigDecimal.valueOf(333.33), 100L,
                List.of(new SalesByDate("2024-01-01", BigDecimal.valueOf(1000.00))),
                List.of(new TopProduct("Product 1", 10)));

        when(analyticsService.getDashboardMetrics("30d")).thenReturn(mockResponse);

        mockMvc.perform(get("/api/analytics/dashboard").param("period", "30d"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSales").value(50000.00))
                .andExpect(jsonPath("$.totalOrders").value(150));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[CF] Get funnel metrics should return data")
    void getFunnelMetrics_ValidRequest_ShouldReturnMetrics() throws Exception {
        FunnelMetricsResponse mockResponse = new FunnelMetricsResponse(1000L, 500L, 100L, 50L, BigDecimal.valueOf(5.0));

        when(analyticsService.getFunnelMetrics("30d")).thenReturn(mockResponse);

        mockMvc.perform(get("/api/analytics/funnel").param("period", "30d"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productViews").value(1000))
                .andExpect(jsonPath("$.cartsCreated").value(500))
                .andExpect(jsonPath("$.ordersCreated").value(100))
                .andExpect(jsonPath("$.ordersPaid").value(50))
                .andExpect(jsonPath("$.conversionRate").value(5.0));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[BC] Dashboard metrics with default period should use 30d")
    void getDashboardMetrics_DefaultPeriod_ShouldUse30d() throws Exception {
        DashboardMetricsResponse mockResponse = new DashboardMetricsResponse(
                BigDecimal.valueOf(50000.00), 150L, BigDecimal.valueOf(333.33), 100L,
                List.of(), List.of());

        when(analyticsService.getDashboardMetrics("30d")).thenReturn(mockResponse);

        mockMvc.perform(get("/api/analytics/dashboard"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[BC] Dashboard metrics with empty data should return zeros")
    void getDashboardMetrics_EmptyData_ShouldReturnZeros() throws Exception {
        DashboardMetricsResponse mockResponse = new DashboardMetricsResponse(
                BigDecimal.ZERO, 0L, BigDecimal.ZERO, 0L,
                List.of(), List.of());

        when(analyticsService.getDashboardMetrics("30d")).thenReturn(mockResponse);

        mockMvc.perform(get("/api/analytics/dashboard").param("period", "30d"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSales").value(0.0))
                .andExpect(jsonPath("$.totalOrders").value(0));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[BC] Funnel metrics with empty data should return zeros")
    void getFunnelMetrics_EmptyData_ShouldReturnZeros() throws Exception {
        FunnelMetricsResponse mockResponse = new FunnelMetricsResponse(0L, 0L, 0L, 0L, BigDecimal.ZERO);

        when(analyticsService.getFunnelMetrics("30d")).thenReturn(mockResponse);

        mockMvc.perform(get("/api/analytics/funnel").param("period", "30d"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productViews").value(0))
                .andExpect(jsonPath("$.cartsCreated").value(0));
    }

    @Test
    @DisplayName("[SA] Dashboard metrics without auth should fail")
    void getDashboardMetrics_Unauthenticated_ShouldFail() throws Exception {
        mockMvc.perform(get("/api/analytics/dashboard")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("[SA] Customer cannot access dashboard metrics")
    void getDashboardMetrics_CustomerRole_ShouldFail() throws Exception {
        mockMvc.perform(get("/api/analytics/dashboard")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("[SA] Customer cannot access funnel metrics")
    void getFunnelMetrics_CustomerRole_ShouldFail() throws Exception {
        mockMvc.perform(get("/api/analytics/funnel")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    @DisplayName("[SA] Employee cannot access analytics (ADMIN only)")
    void getDashboardMetrics_EmployeeRole_ShouldFail() throws Exception {
        mockMvc.perform(get("/api/analytics/dashboard")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser
    @DisplayName("[CF] Record analytics event should succeed")
    void recordEvent_ValidRequest_ShouldSucceed() throws Exception {
        String json = String.format("{\"userId\":\"%s\",\"eventType\":\"page_view\",\"metadata\":{\"pagePath\":\"/home\"}}",
                UUID.randomUUID());
        
        mockMvc.perform(post("/api/analytics/events")
                .contentType("application/json")
                .content(json))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[SD] Dashboard metrics should not expose sensitive internal data")
    void getDashboardMetrics_ShouldNotExposeSensitiveData() throws Exception {
        DashboardMetricsResponse mockResponse = new DashboardMetricsResponse(
                BigDecimal.valueOf(50000.00), 150L, BigDecimal.valueOf(333.33), 100L,
                List.of(), List.of());

        when(analyticsService.getDashboardMetrics("30d")).thenReturn(mockResponse);

        mockMvc.perform(get("/api/analytics/dashboard").param("period", "30d"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.databaseUrl").doesNotExist())
                .andExpect(jsonPath("$.apiKey").doesNotExist())
                .andExpect(jsonPath("$.secret").doesNotExist())
                .andExpect(jsonPath("$.internalIds").doesNotExist());
    }
}
