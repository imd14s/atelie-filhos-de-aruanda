package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.application.dto.admin.FeatureFlagRequest;
import com.atelie.ecommerce.application.dto.admin.FeatureFlagResponse;
import com.atelie.ecommerce.application.service.feature.FeatureFlagService;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.domain.feature.model.FeatureFlag;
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
import org.springframework.data.domain.*;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * DDT Tests for AdminFeatureFlagController - Feature Flag Management
 * 
 * Coverage:
 * - [Happy Path] List feature flags with pagination
 * - [Happy Path] Create new feature flag
 * - [Happy Path] Update existing feature flag
 * - [Security] Unauthorized access blocked
 * - [Edge Case] Empty feature flag list
 * - [Edge Case] Feature flag with null value
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminFeatureFlagControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private FeatureFlagService featureFlagService;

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
     * DDT Test Data: Feature Flag List Scenarios
     */
    static Stream<Arguments> featureFlagListScenarios() {
        return Stream.of(
            Arguments.of(
                "Happy Path - List with multiple flags",
                new PageImpl<>(List.of(
                    createMockFeatureFlag("FEATURE_NEW_UI", true, "{\"theme\":\"dark\"}"),
                    createMockFeatureFlag("FEATURE_DISCOUNT", false, null)
                ), PageRequest.of(0, 10), 2),
                2
            ),
            Arguments.of(
                "Edge Case - Empty feature flag list",
                new PageImpl<>(List.of(), PageRequest.of(0, 10), 0),
                0
            ),
            Arguments.of(
                "Happy Path - List with enabled and disabled flags",
                new PageImpl<>(List.of(
                    createMockFeatureFlag("FEATURE_A", true, null),
                    createMockFeatureFlag("FEATURE_B", false, "{\"reason\":\"testing\"}")
                ), PageRequest.of(0, 10), 2),
                2
            )
        );
    }

    private static FeatureFlag createMockFeatureFlag(String key, boolean enabled, String valueJson) {
        FeatureFlag flag = mock(FeatureFlag.class);
        when(flag.getFlagKey()).thenReturn(key);
        when(flag.isEnabled()).thenReturn(enabled);
        when(flag.getValueJson()).thenReturn(valueJson);
        when(flag.getUpdatedAt()).thenReturn(LocalDateTime.now());
        return flag;
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("featureFlagListScenarios")
    @DisplayName("GET /api/admin/features - DDT scenarios")
    void listFeatureFlags_ShouldReturnCorrectData(
            String description,
            Page<FeatureFlag> mockFlags,
            int expectedSize
    ) throws Exception {
        mockAuthentication(adminPrincipal);
        
        when(featureFlagService.listAll(any(Pageable.class))).thenReturn(mockFlags);

        mockMvc.perform(get("/api/admin/features"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray())
            .andExpect(jsonPath("$.content.length()").value(expectedSize));

        verify(featureFlagService, times(1)).listAll(any(Pageable.class));
    }

    /**
     * DDT Test Data: Create/Update Feature Flag Scenarios
     */
    static Stream<Arguments> createUpdateFeatureFlagScenarios() {
        return Stream.of(
            Arguments.of(
                "Happy Path - Create new feature flag",
                "FEATURE_NEW_CHECKOUT",
                true,
                "{\"config\":\"value\"}"
            ),
            Arguments.of(
                "Happy Path - Update existing feature flag",
                "FEATURE_EXISTING",
                false,
                "{\"updated\":true}"
            ),
            Arguments.of(
                "Edge Case - Feature flag without valueJson",
                "FEATURE_SIMPLE",
                true,
                null
            )
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("createUpdateFeatureFlagScenarios")
    @DisplayName("POST /api/admin/features - DDT scenarios")
    void createOrUpdateFeatureFlag_ShouldSucceed(
            String description,
            String flagKey,
            boolean enabled,
            String valueJson
    ) throws Exception {
        mockAuthentication(adminPrincipal);
        
        FeatureFlag mockFlag = createMockFeatureFlag(flagKey, enabled, valueJson);
        when(featureFlagService.createOrUpdate(eq(flagKey), eq(enabled), eq(valueJson))).thenReturn(mockFlag);

        String requestBody = String.format(
            "{\"flagKey\":\"%s\",\"enabled\":%s,\"valueJson\":%s}",
            flagKey,
            enabled,
            valueJson != null ? "\"" + valueJson.replace("\"", "\\\"") + "\"" : "null"
        );

        mockMvc.perform(post("/api/admin/features")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.flagKey").value(flagKey))
            .andExpect(jsonPath("$.enabled").value(enabled));

        verify(featureFlagService, times(1)).createOrUpdate(eq(flagKey), eq(enabled), eq(valueJson));
    }

    @Test
    @DisplayName("Security - GET /api/admin/features - Should deny access for customer")
    void listFeatureFlags_ShouldDenyAccessForCustomer() throws Exception {
        mockAuthentication(customerPrincipal);

        mockMvc.perform(get("/api/admin/features"))
            .andExpect(status().isForbidden());

        verify(featureFlagService, never()).listAll(any());
    }

    @Test
    @DisplayName("Security - POST /api/admin/features - Should deny access for customer")
    void createFeatureFlag_ShouldDenyAccessForCustomer() throws Exception {
        mockAuthentication(customerPrincipal);

        mockMvc.perform(post("/api/admin/features")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"flagKey\":\"TEST\",\"enabled\":true}"))
            .andExpect(status().isForbidden());

        verify(featureFlagService, never()).createOrUpdate(any(), anyBoolean(), any());
    }

    @Test
    @DisplayName("Integration - Feature flag service is called with correct parameters")
    void createFeatureFlag_ShouldCallServiceCorrectly() throws Exception {
        mockAuthentication(adminPrincipal);
        FeatureFlag mockFlag = createMockFeatureFlag("TEST_KEY", true, "{\"test\":true}");
        when(featureFlagService.createOrUpdate("TEST_KEY", true, "{\"test\":true}")).thenReturn(mockFlag);

        mockMvc.perform(post("/api/admin/features")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"flagKey\":\"TEST_KEY\",\"enabled\":true,\"valueJson\":\"{\\\"test\\\":true}\"}"))
            .andExpect(status().isOk());

        verify(featureFlagService, times(1)).createOrUpdate("TEST_KEY", true, "{\"test\":true}");
    }
}
