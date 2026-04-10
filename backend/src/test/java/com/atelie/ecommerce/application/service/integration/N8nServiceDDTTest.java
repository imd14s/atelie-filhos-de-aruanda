package com.atelie.ecommerce.application.service.integration;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("[DDT] N8nService - Data-Driven Tests")
class N8nServiceDDTTest {

    @Mock
    private RestTemplate restTemplate;

    @Mock
    private DynamicConfigService configService;

    private N8nService n8nService;

    @BeforeEach
    void setUp() {
        n8nService = new N8nService(restTemplate, configService);
    }

    @Test
    @DisplayName("[CF] Is automation enabled when key exists and true should return true")
    void isAutomationEnabled_KeyExistsTrue_ShouldReturnTrue() {
        when(configService.containsKey("N8N_Automation_Enabled")).thenReturn(true);
        when(configService.requireBoolean("N8N_Automation_Enabled")).thenReturn(true);

        boolean result = n8nService.isAutomationEnabled();

        assertTrue(result);
    }

    @Test
    @DisplayName("[CF] Is automation enabled when key exists and false should return false")
    void isAutomationEnabled_KeyExistsFalse_ShouldReturnFalse() {
        when(configService.containsKey("N8N_Automation_Enabled")).thenReturn(true);
        when(configService.requireBoolean("N8N_Automation_Enabled")).thenReturn(false);

        boolean result = n8nService.isAutomationEnabled();

        assertFalse(result);
    }

    @Test
    @DisplayName("[CF] Is automation enabled when key does not exist should return false")
    void isAutomationEnabled_KeyNotExists_ShouldReturnFalse() {
        when(configService.containsKey("N8N_Automation_Enabled")).thenReturn(false);

        boolean result = n8nService.isAutomationEnabled();

        assertFalse(result);
    }

    @Test
    @DisplayName("[CF] Send low stock alert when disabled should not call API")
    void sendLowStockAlert_Disabled_ShouldNotCallApi() {
        when(configService.containsKey("N8N_Automation_Enabled")).thenReturn(false);

        n8nService.sendLowStockAlert("Test Product", 5, 10);

        verify(restTemplate, never()).postForEntity(anyString(), any(), any(Class.class));
    }

    @Test
    @DisplayName("[CF] Send low stock alert when enabled should call API")
    void sendLowStockAlert_Enabled_ShouldCallApi() {
        when(configService.containsKey("N8N_Automation_Enabled")).thenReturn(true);
        when(configService.requireBoolean("N8N_Automation_Enabled")).thenReturn(true);
        when(configService.requireString("N8N_WEBHOOK_URL")).thenReturn("https://n8n.example.com/webhook");

        when(restTemplate.postForEntity(anyString(), any(), any(Class.class)))
            .thenReturn(null);

        assertDoesNotThrow(() -> n8nService.sendLowStockAlert("Test Product", 5, 10));

        verify(restTemplate).postForEntity(
            eq("https://n8n.example.com/webhook"),
            any(),
            eq(String.class)
        );
    }

    @Test
    @DisplayName("[BC] Send low stock alert with zero stock should be handled")
    void sendLowStockAlert_ZeroStock_ShouldBeHandled() {
        when(configService.containsKey("N8N_Automation_Enabled")).thenReturn(true);
        when(configService.requireBoolean("N8N_Automation_Enabled")).thenReturn(true);
        when(configService.requireString("N8N_WEBHOOK_URL")).thenReturn("https://n8n.example.com/webhook");

        when(restTemplate.postForEntity(anyString(), any(), any(Class.class)))
            .thenReturn(null);

        assertDoesNotThrow(() -> n8nService.sendLowStockAlert("Test Product", 0, 10));
    }

    @Test
    @DisplayName("[BC] Send low stock alert with API error should be handled silently")
    void sendLowStockAlert_ApiError_ShouldBeHandledSilently() {
        when(configService.containsKey("N8N_Automation_Enabled")).thenReturn(true);
        when(configService.requireBoolean("N8N_Automation_Enabled")).thenReturn(true);
        when(configService.requireString("N8N_WEBHOOK_URL")).thenReturn("https://n8n.example.com/webhook");

        when(restTemplate.postForEntity(anyString(), any(), any(Class.class)))
            .thenThrow(new RuntimeException("Connection refused"));

        assertDoesNotThrow(() -> n8nService.sendLowStockAlert("Test Product", 5, 10));
    }

    @Test
    @DisplayName("[FE] Send low stock alert with null product name should be handled")
    void sendLowStockAlert_NullProductName_ShouldBeHandled() {
        when(configService.containsKey("N8N_Automation_Enabled")).thenReturn(true);
        when(configService.requireBoolean("N8N_Automation_Enabled")).thenReturn(true);
        when(configService.requireString("N8N_WEBHOOK_URL")).thenReturn("https://n8n.example.com/webhook");

        when(restTemplate.postForEntity(anyString(), any(), any(Class.class)))
            .thenReturn(null);

        assertDoesNotThrow(() -> n8nService.sendLowStockAlert(null, 5, 10));
    }
}