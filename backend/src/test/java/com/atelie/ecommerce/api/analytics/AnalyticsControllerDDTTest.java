package com.atelie.ecommerce.api.analytics;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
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
import com.atelie.ecommerce.domain.analytics.model.CustomerProfileResponse;
import com.atelie.ecommerce.domain.analytics.model.DashboardMetricsResponse;
import com.atelie.ecommerce.domain.analytics.model.DashboardMetricsResponse.SalesByDate;
import com.atelie.ecommerce.domain.analytics.model.DashboardMetricsResponse.TopProduct;
import com.atelie.ecommerce.domain.analytics.model.DemographicMetricsResponse;
import com.atelie.ecommerce.domain.analytics.model.FunnelMetricsResponse;
import com.atelie.ecommerce.domain.analytics.model.PerformanceMetricsResponse;
import com.atelie.ecommerce.domain.analytics.model.ProductPerformanceResponse;
import com.atelie.ecommerce.domain.analytics.model.RetentionMetricsResponse;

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

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[CF] Get retention metrics should return retention data")
    void getRetentionMetrics_ValidRequest_ShouldReturnMetrics() throws Exception {
        RetentionMetricsResponse mockResponse = new RetentionMetricsResponse(
            BigDecimal.valueOf(100000.00), BigDecimal.valueOf(250.00),
            500L, 150L, BigDecimal.valueOf(30.0), BigDecimal.valueOf(500.00));

        when(analyticsService.getRetentionMetrics()).thenReturn(mockResponse);

        mockMvc.perform(get("/api/analytics/retention"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalRevenue").value(100000.00))
            .andExpect(jsonPath("$.totalCustomers").value(500))
            .andExpect(jsonPath("$.returningCustomers").value(150))
            .andExpect(jsonPath("$.returningRate").value(30.0));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[CF] Get retention metrics with zero values should return zeros")
    void getRetentionMetrics_EmptyData_ShouldReturnZeros() throws Exception {
        RetentionMetricsResponse mockResponse = new RetentionMetricsResponse(
            BigDecimal.ZERO, BigDecimal.ZERO, 0L, 0L, BigDecimal.ZERO, BigDecimal.ZERO);

        when(analyticsService.getRetentionMetrics()).thenReturn(mockResponse);

        mockMvc.perform(get("/api/analytics/retention"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalRevenue").value(0.0))
            .andExpect(jsonPath("$.returningRate").value(0.0));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[CF] Get customer profile with valid query should return profile")
    void getCustomerProfile_ValidQuery_ShouldReturnProfile() throws Exception {
        CustomerProfileResponse mockResponse = new CustomerProfileResponse(
            "cust-123", "John Doe", "john@example.com", "2023-01-15",
            BigDecimal.valueOf(5000.00), 25L, BigDecimal.valueOf(200.00),
            List.of(), List.of(), List.of(), List.of());

        when(analyticsService.getCustomerProfile("john@example.com")).thenReturn(mockResponse);

        mockMvc.perform(get("/api/analytics/customer-profile").param("query", "john@example.com"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("cust-123"))
            .andExpect(jsonPath("$.name").value("John Doe"))
            .andExpect(jsonPath("$.email").value("john@example.com"))
            .andExpect(jsonPath("$.totalOrders").value(25));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[BC] Get customer profile with no result should return 404")
    void getCustomerProfile_NoResult_ShouldReturn404() throws Exception {
        when(analyticsService.getCustomerProfile("notfound@example.com")).thenReturn(null);

        mockMvc.perform(get("/api/analytics/customer-profile").param("query", "notfound@example.com"))
            .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[BC] Get customer profile with empty query should handle gracefully")
    void getCustomerProfile_EmptyQuery_ShouldHandleGracefully() throws Exception {
        when(analyticsService.getCustomerProfile("")).thenReturn(null);

        mockMvc.perform(get("/api/analytics/customer-profile").param("query", ""))
            .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[CF] Get performance metrics should return performance data")
    void getPerformanceMetrics_ValidRequest_ShouldReturnMetrics() throws Exception {
        PerformanceMetricsResponse mockResponse = new PerformanceMetricsResponse(
            10000L, 200L, 50L, BigDecimal.valueOf(2.5),
            BigDecimal.valueOf(150.5), 86400L);

        when(analyticsService.getPerformanceMetrics()).thenReturn(mockResponse);

        mockMvc.perform(get("/api/analytics/performance"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalRequests").value(10000))
            .andExpect(jsonPath("$.errorCount4xx").value(200))
            .andExpect(jsonPath("$.errorCount5xx").value(50))
            .andExpect(jsonPath("$.errorRate").value(2.5))
            .andExpect(jsonPath("$.avgResponseTimeMs").value(150.5))
            .andExpect(jsonPath("$.uptime").value(86400));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[BC] Get performance metrics with zero values should return zeros")
    void getPerformanceMetrics_EmptyData_ShouldReturnZeros() throws Exception {
        PerformanceMetricsResponse mockResponse = new PerformanceMetricsResponse(
            0L, 0L, 0L, BigDecimal.ZERO, BigDecimal.ZERO, 0L);

        when(analyticsService.getPerformanceMetrics()).thenReturn(mockResponse);

        mockMvc.perform(get("/api/analytics/performance"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalRequests").value(0))
            .andExpect(jsonPath("$.errorRate").value(0.0));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[CF] Get product performance should return product data")
    void getProductPerformance_ValidRequest_ShouldReturnMetrics() throws Exception {
        List<ProductPerformanceResponse> mockResponse = List.of(
            new ProductPerformanceResponse("prod-1", "Product A", BigDecimal.valueOf(99.90),
                "http://img.com/a.jpg", 500L, 100L, 50L, BigDecimal.valueOf(50.0), BigDecimal.valueOf(8.5)),
            new ProductPerformanceResponse("prod-2", "Product B", BigDecimal.valueOf(149.90),
                "http://img.com/b.jpg", 300L, 80L, 30L, BigDecimal.valueOf(62.5), BigDecimal.valueOf(7.0)));

        when(analyticsService.getProductPerformanceMetrics("30d")).thenReturn(mockResponse);

        mockMvc.perform(get("/api/analytics/product-performance").param("period", "30d"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value("prod-1"))
            .andExpect(jsonPath("$[0].name").value("Product A"))
            .andExpect(jsonPath("$[0].views").value(500))
            .andExpect(jsonPath("$[0].purchases").value(50))
            .andExpect(jsonPath("$[1].id").value("prod-2"))
            .andExpect(jsonPath("$[1].name").value("Product B"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[CF] Get product performance with default period should use 30d")
    void getProductPerformance_DefaultPeriod_ShouldUse30d() throws Exception {
        List<ProductPerformanceResponse> mockResponse = List.of();

        when(analyticsService.getProductPerformanceMetrics("30d")).thenReturn(mockResponse);

        mockMvc.perform(get("/api/analytics/product-performance"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[BC] Get product performance with empty data should return empty array")
    void getProductPerformance_EmptyData_ShouldReturnEmptyArray() throws Exception {
        List<ProductPerformanceResponse> mockResponse = List.of();

        when(analyticsService.getProductPerformanceMetrics("7d")).thenReturn(mockResponse);

        mockMvc.perform(get("/api/analytics/product-performance").param("period", "7d"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[CF] Get demographic metrics should return demographic data")
    void getDemographicMetrics_ValidRequest_ShouldReturnMetrics() throws Exception {
        DemographicMetricsResponse mockResponse = new DemographicMetricsResponse(
            1000L, 500L,
            Map.of("Desktop", 600L, "Mobile", 800L, "Tablet", 100L),
            Map.of("SP", 400L, "RJ", 300L, "MG", 200L, "Other", 600L),
            Map.of("18-24", 150L, "25-34", 400L, "35-44", 300L, "45+", 150L),
            Map.of("M", 600L, "F", 400L));

        when(analyticsService.getDemographicMetrics()).thenReturn(mockResponse);

        mockMvc.perform(get("/api/analytics/demographics"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.loggedUsers").value(1000))
            .andExpect(jsonPath("$.guestUsers").value(500))
            .andExpect(jsonPath("$.devices.Desktop").value(600))
            .andExpect(jsonPath("$.devices.Mobile").value(800))
            .andExpect(jsonPath("$.locations.SP").value(400))
            .andExpect(jsonPath("$.ageGroups.25-34").value(400))
            .andExpect(jsonPath("$.genderGroups.M").value(600));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[BC] Get demographic metrics with zero values should return zeros")
    void getDemographicMetrics_EmptyData_ShouldReturnZeros() throws Exception {
        DemographicMetricsResponse mockResponse = new DemographicMetricsResponse(
            0L, 0L, Map.of(), Map.of(), Map.of(), Map.of());

        when(analyticsService.getDemographicMetrics()).thenReturn(mockResponse);

        mockMvc.perform(get("/api/analytics/demographics"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.loggedUsers").value(0))
            .andExpect(jsonPath("$.guestUsers").value(0))
            .andExpect(jsonPath("$.devices").isEmpty());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("[SA] Customer cannot access retention metrics")
    void getRetentionMetrics_CustomerRole_ShouldFail() throws Exception {
        mockMvc.perform(get("/api/analytics/retention")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("[SA] Customer cannot access customer profile")
    void getCustomerProfile_CustomerRole_ShouldFail() throws Exception {
        mockMvc.perform(get("/api/analytics/customer-profile").param("query", "test@example.com"))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("[SA] Customer cannot access performance metrics")
    void getPerformanceMetrics_CustomerRole_ShouldFail() throws Exception {
        mockMvc.perform(get("/api/analytics/performance")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("[SA] Customer cannot access product performance")
    void getProductPerformance_CustomerRole_ShouldFail() throws Exception {
        mockMvc.perform(get("/api/analytics/product-performance")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("[SA] Customer cannot access demographic metrics")
    void getDemographicMetrics_CustomerRole_ShouldFail() throws Exception {
        mockMvc.perform(get("/api/analytics/demographics")).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("[SA] Retention metrics without auth should fail")
    void getRetentionMetrics_Unauthenticated_ShouldFail() throws Exception {
        mockMvc.perform(get("/api/analytics/retention")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("[SA] Customer profile without auth should fail")
    void getCustomerProfile_Unauthenticated_ShouldFail() throws Exception {
        mockMvc.perform(get("/api/analytics/customer-profile").param("query", "test"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("[SA] Performance metrics without auth should fail")
    void getPerformanceMetrics_Unauthenticated_ShouldFail() throws Exception {
        mockMvc.perform(get("/api/analytics/performance")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("[SA] Product performance without auth should fail")
    void getProductPerformance_Unauthenticated_ShouldFail() throws Exception {
        mockMvc.perform(get("/api/analytics/product-performance")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("[SA] Demographic metrics without auth should fail")
    void getDemographicMetrics_Unauthenticated_ShouldFail() throws Exception {
        mockMvc.perform(get("/api/analytics/demographics")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[SD] Retention metrics should not expose sensitive data")
    void getRetentionMetrics_ShouldNotExposeSensitiveData() throws Exception {
        RetentionMetricsResponse mockResponse = new RetentionMetricsResponse(
            BigDecimal.valueOf(100000.00), BigDecimal.valueOf(250.00),
            500L, 150L, BigDecimal.valueOf(30.0), BigDecimal.valueOf(500.00));

        when(analyticsService.getRetentionMetrics()).thenReturn(mockResponse);

        mockMvc.perform(get("/api/analytics/retention"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.databaseUrl").doesNotExist())
            .andExpect(jsonPath("$.apiKey").doesNotExist());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[SD] Customer profile should not expose sensitive data")
    void getCustomerProfile_ShouldNotExposeSensitiveData() throws Exception {
        CustomerProfileResponse mockResponse = new CustomerProfileResponse(
            "cust-123", "John Doe", "john@example.com", "2023-01-15",
            BigDecimal.valueOf(5000.00), 25L, BigDecimal.valueOf(200.00),
            List.of(), List.of(), List.of(), List.of());

        when(analyticsService.getCustomerProfile("john@example.com")).thenReturn(mockResponse);

        mockMvc.perform(get("/api/analytics/customer-profile").param("query", "john@example.com"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.password").doesNotExist())
            .andExpect(jsonPath("$.internalId").doesNotExist());
    }
}
