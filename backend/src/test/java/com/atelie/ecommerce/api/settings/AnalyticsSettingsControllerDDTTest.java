package com.atelie.ecommerce.api.settings;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.atelie.ecommerce.application.service.config.SystemConfigService;
import com.atelie.ecommerce.domain.config.SystemConfig;

/**
 * DDT Test for AnalyticsSettingsController - Security and Boundary focused.
 * 
 * [CF] Caminho Feliz: Normal settings access scenarios
 * [BC] Boundary: Edge cases with empty settings
 * [FE] Falha Dominio: Invalid settings scenarios
 * [SA] Security Access: Authorization tests for ADMIN only access
 * [SD] Security Data: Sensitive settings exposure prevention
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("[DDT] AnalyticsSettingsController - Data Driven Tests")
class AnalyticsSettingsControllerDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SystemConfigService systemConfigService;

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[CF] Get analytics config should return settings")
    void getAnalyticsConfig_ValidRequest_ShouldReturnSettings() throws Exception {
        SystemConfig config1 = new SystemConfig("analytics.enabled", "true");
        SystemConfig config2 = new SystemConfig("analytics.trackingId", "UA-123456");

        when(systemConfigService.getAllCurrentSystemConfigsAsList())
                .thenReturn(List.of(config1, config2));

        mockMvc.perform(get("/api/settings/analytics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[CF] Get analytics config with multiple settings should return all")
    void getAnalyticsConfig_MultipleSettings_ShouldReturnAll() throws Exception {
        SystemConfig config1 = new SystemConfig("analytics.enabled", "true");
        SystemConfig config2 = new SystemConfig("analytics.trackingId", "UA-123456");
        SystemConfig config3 = new SystemConfig("analytics.anonymizeIp", "true");

        when(systemConfigService.getAllCurrentSystemConfigsAsList())
                .thenReturn(List.of(config1, config2, config3));

        mockMvc.perform(get("/api/settings/analytics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[BC] Get analytics config with empty settings should return empty array")
    void getAnalyticsConfig_EmptySettings_ShouldReturnEmptyArray() throws Exception {
        when(systemConfigService.getAllCurrentSystemConfigsAsList()).thenReturn(List.of());

        mockMvc.perform(get("/api/settings/analytics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[BC] Get analytics config with single setting should return correctly")
    void getAnalyticsConfig_SingleSetting_ShouldReturnCorrectly() throws Exception {
        SystemConfig config = new SystemConfig("analytics.enabled", "true");
        when(systemConfigService.getAllCurrentSystemConfigsAsList()).thenReturn(List.of(config));

        mockMvc.perform(get("/api/settings/analytics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[FE] Get analytics config with service error should fail")
    void getAnalyticsConfig_ServiceError_ShouldFail() throws Exception {
        when(systemConfigService.getAllCurrentSystemConfigsAsList())
                .thenThrow(new RuntimeException("Database connection failed"));

        mockMvc.perform(get("/api/settings/analytics"))
                .andExpect(status().is5xxServerError());
    }

    @Test
    @DisplayName("[SA] Get analytics config without auth should fail")
    void getAnalyticsConfig_Unauthenticated_ShouldFail() throws Exception {
        mockMvc.perform(get("/api/settings/analytics"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("[SA] Customer cannot access analytics settings")
    void getAnalyticsConfig_CustomerRole_ShouldFail() throws Exception {
        mockMvc.perform(get("/api/settings/analytics"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    @DisplayName("[SA] Employee cannot access analytics settings")
    void getAnalyticsConfig_EmployeeRole_ShouldFail() throws Exception {
        mockMvc.perform(get("/api/settings/analytics"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[SD] Analytics config should not expose sensitive patterns")
    void getAnalyticsConfig_ShouldNotExposeSensitivePatterns() throws Exception {
        SystemConfig config1 = new SystemConfig("analytics.enabled", "true");
        SystemConfig config2 = new SystemConfig("analytics.trackingId", "UA-123456");

        when(systemConfigService.getAllCurrentSystemConfigsAsList())
                .thenReturn(List.of(config1, config2));

        mockMvc.perform(get("/api/settings/analytics"))
                .andExpect(status().isOk())
                .andExpect(result -> {
                    String response = result.getResponse().getContentAsString();
                    if (response.contains("password") || response.contains("secret")) {
                        throw new AssertionError("Response should not expose sensitive patterns");
                    }
                });
    }
}
