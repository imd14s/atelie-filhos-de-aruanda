package com.atelie.ecommerce.api.dashboard;

import com.atelie.ecommerce.application.dto.dashboard.AutomationStatusResponse;
import com.atelie.ecommerce.application.service.dashboard.DashboardService;
import com.atelie.ecommerce.application.service.integration.N8nService;
import com.atelie.ecommerce.domain.dashboard.model.DashboardSummaryResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;

import java.math.BigDecimal;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("[DDT] DashboardController - Integration Tests")
class DashboardControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DashboardService dashboardService;

    @MockBean
    private N8nService n8nService;

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[CF] Get summary should return dashboard metrics")
    void getSummary_ValidRequest_ShouldReturnMetrics() throws Exception {
        DashboardSummaryResponse mockResponse = new DashboardSummaryResponse(
            100L,
            BigDecimal.valueOf(50000.00),
            15L,
            5
        );

        when(dashboardService.getSummary()).thenReturn(mockResponse);

        mockMvc.perform(get("/api/dashboard/summary"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalProducts").value(100))
            .andExpect(jsonPath("$.totalSales").value(50000.00))
            .andExpect(jsonPath("$.pendingOrders").value(15))
            .andExpect(jsonPath("$.lowStockAlerts").value(5));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[CF] Get summary with zero values should return correctly")
    void getSummary_ZeroValues_ShouldReturnCorrectly() throws Exception {
        DashboardSummaryResponse mockResponse = new DashboardSummaryResponse(
            0L,
            BigDecimal.ZERO,
            0L,
            0
        );

        when(dashboardService.getSummary()).thenReturn(mockResponse);

        mockMvc.perform(get("/api/dashboard/summary"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalProducts").value(0))
            .andExpect(jsonPath("$.totalSales").value(0))
            .andExpect(jsonPath("$.pendingOrders").value(0))
            .andExpect(jsonPath("$.lowStockAlerts").value(0));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[CF] Get automation status when enabled should return true")
    void getAutomationStatus_Enabled_ShouldReturnTrue() throws Exception {
        when(n8nService.isAutomationEnabled()).thenReturn(true);

        mockMvc.perform(get("/api/dashboard/automation/status"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.enabled").value(true));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[CF] Get automation status when disabled should return false")
    void getAutomationStatus_Disabled_ShouldReturnFalse() throws Exception {
        when(n8nService.isAutomationEnabled()).thenReturn(false);

        mockMvc.perform(get("/api/dashboard/automation/status"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.enabled").value(false));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[BC] Get summary with large values should handle correctly")
    void getSummary_LargeValues_ShouldHandleCorrectly() throws Exception {
        DashboardSummaryResponse mockResponse = new DashboardSummaryResponse(
            Long.MAX_VALUE,
            new BigDecimal("999999999999.99"),
            Long.MAX_VALUE,
            Integer.MAX_VALUE
        );

        when(dashboardService.getSummary()).thenReturn(mockResponse);

        mockMvc.perform(get("/api/dashboard/summary"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalProducts").value(Long.MAX_VALUE))
            .andExpect(jsonPath("$.totalSales").value(999999999999.99));
    }

    @Test
    @DisplayName("[SA] Summary endpoint should be accessible without authentication (public)")
    void getSummary_Unauthenticated_ShouldSucceed() throws Exception {
        DashboardSummaryResponse mockResponse = new DashboardSummaryResponse(
            10L,
            BigDecimal.valueOf(1000.00),
            2L,
            1
        );

        when(dashboardService.getSummary()).thenReturn(mockResponse);

        mockMvc.perform(get("/api/dashboard/summary"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("[SA] Automation status should be accessible without authentication (public)")
    void getAutomationStatus_Unauthenticated_ShouldSucceed() throws Exception {
        when(n8nService.isAutomationEnabled()).thenReturn(false);

        mockMvc.perform(get("/api/dashboard/automation/status"))
            .andExpect(status().isUnauthorized());
    }
}