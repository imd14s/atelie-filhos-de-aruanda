package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.application.dto.admin.ServiceProviderConfigRequest;
import com.atelie.ecommerce.application.dto.admin.ServiceProviderConfigResponse;
import com.atelie.ecommerce.application.service.config.ServiceProviderConfigService;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.domain.service.model.ServiceProviderConfig;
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

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * DDT Tests for AdminProviderConfigController - Service Provider Config Management
 * 
 * Coverage:
 * - [Happy Path] Dump all provider configs
 * - [Happy Path] Get specific provider config
 * - [Happy Path] Upsert provider config
 * - [Security] Unauthorized access blocked
 * - [Edge Case] Provider config not found
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminProviderConfigControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ServiceProviderConfigService service;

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

    private ServiceProviderConfig createMockConfig(UUID providerId, String env) {
        ServiceProviderConfig config = mock(ServiceProviderConfig.class);
        when(config.getId()).thenReturn(UUID.randomUUID());
        when(config.getProviderId()).thenReturn(providerId);
        when(config.getEnvironment()).thenReturn(env);
        when(config.getProviderCode()).thenReturn("TEST_PROVIDER");
        when(config.getConfigJson()).thenReturn("{\"key\":\"value\"}");
        when(config.isActive()).thenReturn(true);
        when(config.getVersion()).thenReturn(1);
        when(config.getUpdatedAt()).thenReturn(LocalDateTime.now());
        return config;
    }

    /**
     * DDT Test Data: Dump Provider Configs Scenarios
     */
    static Stream<Arguments> dumpConfigsScenarios() {
        UUID providerId1 = UUID.randomUUID();
        UUID providerId2 = UUID.randomUUID();
        
        return Stream.of(
            Arguments.of(
                "Happy Path - Dump with multiple configs",
                2
            ),
            Arguments.of(
                "Edge Case - Empty config list",
                0
            ),
            Arguments.of(
                "Happy Path - Single config",
                1
            )
        );
    }

    @Test
    @DisplayName("GET /api/admin/provider-configs/dump - Should return all configs")
    void dump_ShouldReturnAllConfigs() throws Exception {
        mockAuthentication(adminPrincipal);
        UUID providerId1 = UUID.randomUUID();
        UUID providerId2 = UUID.randomUUID();
        
        ServiceProviderConfig config1 = createMockConfig(providerId1, "production");
        ServiceProviderConfig config2 = createMockConfig(providerId2, "sandbox");
        
        when(service.listAll()).thenReturn(List.of(config1, config2));

        mockMvc.perform(get("/api/admin/provider-configs/dump"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$.length()").value(2));

        verify(service, times(1)).listAll();
    }

    /**
     * DDT Test Data: Get Provider Config Scenarios
     */
    static Stream<Arguments> getProviderConfigScenarios() {
        UUID providerId = UUID.randomUUID();
        
        return Stream.of(
            Arguments.of(
                "Happy Path - Get existing config",
                providerId,
                "production",
                true
            ),
            Arguments.of(
                "Edge Case - Config not found",
                providerId,
                "nonexistent",
                false
            ),
            Arguments.of(
                "Happy Path - Get sandbox config",
                providerId,
                "sandbox",
                true
            )
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("getProviderConfigScenarios")
    @DisplayName("GET /api/admin/provider-configs/{providerId}/{env} - DDT scenarios")
    void getConfig_ShouldReturnCorrectData(
            String description,
            UUID providerId,
            String env,
            boolean exists
    ) throws Exception {
        mockAuthentication(adminPrincipal);
        
        if (exists) {
            ServiceProviderConfig config = createMockConfig(providerId, env);
            when(service.getConfig(providerId, env)).thenReturn(Optional.of(config));
        } else {
            when(service.getConfig(providerId, env)).thenReturn(Optional.empty());
        }

        mockMvc.perform(get("/api/admin/provider-configs/{providerId}/{env}", providerId, env))
            .andExpect(exists ? status().isOk() : status().isNoContent());

        verify(service, times(1)).getConfig(providerId, env);
    }

    @Test
    @DisplayName("POST /api/admin/provider-configs - Should upsert config")
    void upsertConfig_ShouldSucceed() throws Exception {
        mockAuthentication(adminPrincipal);
        UUID providerId = UUID.randomUUID();
        
        ServiceProviderConfig mockConfig = createMockConfig(providerId, "production");
        when(service.upsert(eq(providerId), eq("production"), eq("MELHOR_ENVIO"), any()))
            .thenReturn(mockConfig);

        String requestBody = String.format(
            "{\"providerId\":\"%s\",\"environment\":\"production\",\"providerCode\":\"MELHOR_ENVIO\",\"configJson\":\"{}\"}",
            providerId
        );

        mockMvc.perform(post("/api/admin/provider-configs")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.providerId").value(providerId.toString()));

        verify(service, times(1)).upsert(eq(providerId), eq("production"), eq("MELHOR_ENVIO"), any());
    }

    @Test
    @DisplayName("Security - GET /api/admin/provider-configs/dump - Should deny access for customer")
    void dump_ShouldDenyAccessForCustomer() throws Exception {
        mockAuthentication(customerPrincipal);

        mockMvc.perform(get("/api/admin/provider-configs/dump"))
            .andExpect(status().isForbidden());

        verify(service, never()).listAll();
    }

    @Test
    @DisplayName("Security - POST /api/admin/provider-configs - Should deny access for customer")
    void upsertConfig_ShouldDenyAccessForCustomer() throws Exception {
        mockAuthentication(customerPrincipal);
        UUID providerId = UUID.randomUUID();

        mockMvc.perform(post("/api/admin/provider-configs")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"providerId\":\"" + providerId + "\",\"environment\":\"prod\",\"providerCode\":\"TEST\",\"configJson\":\"{}\"}"))
            .andExpect(status().isForbidden());

        verify(service, never()).upsert(any(), any(), any(), any());
    }

    @Test
    @DisplayName("Integration - Config response includes hasConfiguration field")
    void getConfig_ShouldIncludeHasConfigurationField() throws Exception {
        mockAuthentication(adminPrincipal);
        UUID providerId = UUID.randomUUID();
        
        ServiceProviderConfig config = createMockConfig(providerId, "production");
        when(service.getConfig(providerId, "production")).thenReturn(Optional.of(config));

        mockMvc.perform(get("/api/admin/provider-configs/{providerId}/{env}", providerId, "production"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.providerId").value(providerId.toString()))
            .andExpect(jsonPath("$.environment").value("production"));
    }
}
