package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.application.dto.admin.SystemConfigRequestDTO;
import com.atelie.ecommerce.application.dto.admin.SystemConfigResponse;
import com.atelie.ecommerce.application.service.config.SystemConfigService;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.domain.common.event.EntityChangedEvent;
import com.atelie.ecommerce.domain.config.SystemConfig;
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
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.*;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.util.List;
import java.util.stream.Stream;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * DDT Tests for AdminConfigController - System Configuration Management
 * 
 * Coverage:
 * - [Happy Path] List all configurations
 * - [Happy Path] Upsert configuration
 * - [Happy Path] Delete configuration
 * - [Security] Unauthorized access blocked
 * - [Edge Case] Empty configuration list
 * - [Validation] Missing configKey should fail
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminConfigControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SystemConfigService systemConfigService;

    @MockBean
    private ApplicationEventPublisher eventPublisher;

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

    /**
     * DDT Test Data: Configuration List Scenarios
     */
    static Stream<Arguments> configListScenarios() {
        return Stream.of(
            Arguments.of(
                "Happy Path - List with multiple configs",
                new PageImpl<>(List.of(
                    new SystemConfig("APP_NAME", "My Store"),
                    new SystemConfig("APP_THEME", "dark")
                )),
                2
            ),
            Arguments.of(
                "Edge Case - Empty configuration list",
                new PageImpl<>(List.of()),
                0
            ),
            Arguments.of(
                "Happy Path - List with various config types",
                new PageImpl<>(List.of(
                    new SystemConfig("PAYMENT_ENABLED", "true"),
                    new SystemConfig("MAX_ITEMS", "100"),
                    new SystemConfig("THEME_COLOR", "#FFFFFF")
                )),
                3
            )
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("configListScenarios")
    @DisplayName("GET /api/admin/configs - DDT scenarios")
    void listConfigs_ShouldReturnCorrectData(
            String description,
            Page<SystemConfig> mockConfigs,
            int expectedSize
    ) throws Exception {
        mockAuthentication(adminPrincipal);
        
        when(systemConfigService.getAllCurrentSystemConfigsAsPage(any(Pageable.class))).thenReturn(mockConfigs);

        mockMvc.perform(get("/api/admin/configs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray())
            .andExpect(jsonPath("$.content.length()").value(expectedSize));

        verify(systemConfigService, times(1)).getAllCurrentSystemConfigsAsPage(any(Pageable.class));
    }

    /**
     * DDT Test Data: Upsert Configuration Scenarios
     */
    static Stream<Arguments> upsertConfigScenarios() {
        return Stream.of(
            Arguments.of(
                "Happy Path - Create new configuration",
                "NEW_CONFIG",
                "new_value"
            ),
            Arguments.of(
                "Happy Path - Update existing configuration",
                "EXISTING_CONFIG",
                "updated_value"
            ),
            Arguments.of(
                "Edge Case - Configuration with empty value",
                "EMPTY_CONFIG",
                ""
            ),
            Arguments.of(
                "Edge Case - Configuration with JSON value",
                "JSON_CONFIG",
                "{\"key\":\"value\",\"nested\":true}"
            )
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("upsertConfigScenarios")
    @DisplayName("POST /api/admin/configs - DDT scenarios")
    void upsertConfig_ShouldSucceed(
            String description,
            String configKey,
            String configValue
    ) throws Exception {
        mockAuthentication(adminPrincipal);
        
        doNothing().when(systemConfigService).upsert(configKey, configValue);

        String requestBody = String.format(
            "{\"configKey\":\"%s\",\"configValue\":\"%s\"}",
            configKey, configValue.replace("\"", "\\\"")
        );

        mockMvc.perform(post("/api/admin/configs")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.configKey").value(configKey));

        verify(systemConfigService, times(1)).upsert(eq(configKey), any());
        verify(eventPublisher, times(1)).publishEvent(any(EntityChangedEvent.class));
    }

    @Test
    @DisplayName("Validation - POST /api/admin/configs - Should reject empty configKey")
    void upsertConfig_ShouldRejectEmptyKey() throws Exception {
        mockAuthentication(adminPrincipal);

        mockMvc.perform(post("/api/admin/configs")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"configKey\":\"\",\"configValue\":\"value\"}"))
            .andExpect(status().isBadRequest());

        verify(systemConfigService, never()).upsert(any(), any());
    }

    @Test
    @DisplayName("DELETE /api/admin/configs/{key} - Should delete configuration")
    void deleteConfig_ShouldSucceed() throws Exception {
        mockAuthentication(adminPrincipal);
        String configKey = "CONFIG_TO_DELETE";
        
        doNothing().when(systemConfigService).delete(configKey);

        mockMvc.perform(delete("/api/admin/configs/{key}", configKey))
            .andExpect(status().isNoContent());

        verify(systemConfigService, times(1)).delete(configKey);
        verify(eventPublisher, times(1)).publishEvent(any(EntityChangedEvent.class));
    }

    @Test
    @DisplayName("Security - GET /api/admin/configs - Should deny access for customer")
    void listConfigs_ShouldDenyAccessForCustomer() throws Exception {
        mockAuthentication(customerPrincipal);

        mockMvc.perform(get("/api/admin/configs"))
            .andExpect(status().isForbidden());

        verify(systemConfigService, never()).getAllCurrentSystemConfigsAsPage(any());
    }

    @Test
    @DisplayName("Security - POST /api/admin/configs - Should deny access for customer")
    void upsertConfig_ShouldDenyAccessForCustomer() throws Exception {
        mockAuthentication(customerPrincipal);

        mockMvc.perform(post("/api/admin/configs")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"configKey\":\"TEST\",\"configValue\":\"value\"}"))
            .andExpect(status().isForbidden());

        verify(systemConfigService, never()).upsert(any(), any());
    }

    @Test
    @DisplayName("Integration - Event publisher called on upsert")
    void upsertConfig_ShouldPublishEvent() throws Exception {
        mockAuthentication(adminPrincipal);
        doNothing().when(systemConfigService).upsert(any(), any());

        mockMvc.perform(post("/api/admin/configs")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"configKey\":\"TEST\",\"configValue\":\"value\"}"))
            .andExpect(status().isOk());

        verify(eventPublisher).publishEvent(argThat(event -> 
            event instanceof EntityChangedEvent && 
            ((EntityChangedEvent) event).getEntityType().equals("SYSTEM_CONFIG")
        ));
    }
}
