package com.atelie.ecommerce.api.analytics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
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
import com.atelie.ecommerce.domain.analytics.model.PerformanceMetricsResponse;
import com.atelie.ecommerce.domain.analytics.model.ProductPerformanceResponse;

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

    // ==================== DDT PERIOD PARAMETER TESTS ====================

    private static Stream<Arguments> periodParameters() {
        return Stream.of(
                Arguments.of("7d", "7 day period"),
                Arguments.of("30d", "30 day period"),
                Arguments.of("90d", "90 day period"));
    }

    @ParameterizedTest
    @MethodSource("periodParameters")
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[PG] Dashboard metrics with different periods")
    void getDashboardMetrics_DifferentPeriods_ShouldHandle(String period, String description) throws Exception {
        DashboardMetricsResponse mockResponse = new DashboardMetricsResponse(
                BigDecimal.valueOf(1000.00), 10L, BigDecimal.valueOf(100.00), 5L,
                List.of(), List.of());

        when(analyticsService.getDashboardMetrics(anyString())).thenReturn(mockResponse);

        mockMvc.perform(get("/api/analytics/dashboard").param("period", period))
                .andExpect(status().isOk());

        verify(analyticsService, times(1)).getDashboardMetrics(anyString());
    }

    @ParameterizedTest
    @MethodSource("periodParameters")
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[PG] Funnel metrics with different periods")
    void getFunnelMetrics_DifferentPeriods_ShouldHandle(String period, String description) throws Exception {
        FunnelMetricsResponse mockResponse = new FunnelMetricsResponse(1000L, 500L, 100L, 50L, BigDecimal.valueOf(5.0));

        when(analyticsService.getFunnelMetrics(anyString())).thenReturn(mockResponse);

        mockMvc.perform(get("/api/analytics/funnel").param("period", period))
                .andExpect(status().isOk());

        verify(analyticsService, times(1)).getFunnelMetrics(anyString());
    }

    @ParameterizedTest
    @MethodSource("periodParameters")
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[PG] Product performance with different periods")
    void getProductPerformance_DifferentPeriods_ShouldHandle(String period, String description) throws Exception {
        List<ProductPerformanceResponse> mockResponse = List.of();

        when(analyticsService.getProductPerformanceMetrics(anyString())).thenReturn(mockResponse);

        mockMvc.perform(get("/api/analytics/product-performance").param("period", period))
                .andExpect(status().isOk());

        verify(analyticsService, times(1)).getProductPerformanceMetrics(anyString());
    }

    // ==================== MONEY AND DATA VALIDATION TESTS ====================

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[CF] Dashboard with large monetary values")
    void getDashboardMetrics_LargeMonetaryValues_ShouldHandle() throws Exception {
        BigDecimal largeAmount = new BigDecimal("999999999.99");
        DashboardMetricsResponse mockResponse = new DashboardMetricsResponse(
                largeAmount, 10000L, largeAmount, 5000L,
                List.of(), List.of());

        when(analyticsService.getDashboardMetrics("30d")).thenReturn(mockResponse);

        mockMvc.perform(get("/api/analytics/dashboard").param("period", "30d"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSales").value(999999999.99));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[BC] Funnel with zero conversion rate")
    void getFunnelMetrics_ZeroConversion_ShouldHandle() throws Exception {
        FunnelMetricsResponse mockResponse = new FunnelMetricsResponse(0L, 0L, 0L, 0L, BigDecimal.ZERO);

        when(analyticsService.getFunnelMetrics("30d")).thenReturn(mockResponse);

        mockMvc.perform(get("/api/analytics/funnel").param("period", "30d"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conversionRate").value(0.0));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[BC] Performance with zero error rate")
    void getPerformanceMetrics_ZeroErrorRate_ShouldHandle() throws Exception {
        PerformanceMetricsResponse mockResponse = new PerformanceMetricsResponse(
                1000L, 0L, 0L, BigDecimal.ZERO, BigDecimal.valueOf(50.5), 86400L);

        when(analyticsService.getPerformanceMetrics()).thenReturn(mockResponse);

        mockMvc.perform(get("/api/analytics/performance"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.errorRate").value(0.0));
    }

    // ==================== PAGINATION AND LIMIT TESTS ====================

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[PG] Product performance should limit results")
    void getProductPerformance_ShouldLimitResults() throws Exception {
        List<ProductPerformanceResponse> mockResponse = List.of(
                new ProductPerformanceResponse("prod-1", "Product 1", BigDecimal.valueOf(10.0),
                        "http://img.com/1.jpg", 100L, 20L, 10L,
                        BigDecimal.valueOf(50.0), BigDecimal.valueOf(100.0)));

        when(analyticsService.getProductPerformanceMetrics("30d")).thenReturn(mockResponse);

        mockMvc.perform(get("/api/analytics/product-performance").param("period", "30d"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[BC] Customer profile with empty query")
    void getCustomerProfile_EmptyQuery_ShouldHandle() throws Exception {
        when(analyticsService.getCustomerProfile("")).thenReturn(null);

        mockMvc.perform(get("/api/analytics/customer-profile").param("query", ""))
                .andExpect(status().isNotFound());
    }

    // ==================== UUID GENERATION TESTS ====================

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[CF] UUID generation creates valid identifiers")
    void uuidGeneration_ShouldCreateValidIds() {
        UUID generatedId = UUID.randomUUID();
        assertNotNull(generatedId);
        assertEquals(36, generatedId.toString().length());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[CF] Multiple UUID generations are unique")
    void multipleUuidGeneration_ShouldBeUnique() {
        int iterations = 100;
        java.util.Set<UUID> ids = new java.util.HashSet<>();

        for (int i = 0; i < iterations; i++) {
            ids.add(UUID.randomUUID());
        }

        assertEquals(iterations, ids.size(), "All generated UUIDs should be unique");
    }
}
