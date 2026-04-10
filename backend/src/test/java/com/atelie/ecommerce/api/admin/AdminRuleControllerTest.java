package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.application.dto.admin.ServiceRoutingRuleRequest;
import com.atelie.ecommerce.application.dto.admin.ServiceRoutingRuleResponse;
import com.atelie.ecommerce.application.service.config.ServiceRoutingRuleService;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.domain.service.model.ServiceRoutingRule;
import com.atelie.ecommerce.domain.service.model.ServiceType;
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
 * DDT Tests for AdminRuleController - Service Routing Rule Management
 * 
 * Coverage:
 * - [Happy Path] List routing rules
 * - [Happy Path] Create routing rule
 * - [Happy Path] Update routing rule
 * - [Happy Path] Delete routing rule
 * - [Security] Unauthorized access blocked
 * - [Edge Case] Empty rule list
 * - [Edge Case] Rule not found for update
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminRuleControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ServiceRoutingRuleService service;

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

    private ServiceRoutingRule createMockRule(UUID id, ServiceType type, int priority) {
        return new ServiceRoutingRule(
            id,
            type,
            "PROVIDER_CODE",
            true,
            priority,
            "{\"match\":\"value\"}",
            "{\"behavior\":\"action\"}",
            LocalDateTime.now(),
            LocalDateTime.now()
        );
    }

    /**
     * DDT Test Data: Rule List Scenarios
     */
    static Stream<Arguments> ruleListScenarios() {
        UUID ruleId1 = UUID.randomUUID();
        UUID ruleId2 = UUID.randomUUID();
        
        return Stream.of(
            Arguments.of(
                "Happy Path - List with multiple rules",
                List.of(
                    new ServiceRoutingRule(ruleId1, ServiceType.SHIPPING, "PROV1", true, 1, "{}", "{}", null, null),
                    new ServiceRoutingRule(ruleId2, ServiceType.PAYMENT, "PROV2", true, 2, "{}", "{}", null, null)
                ),
                null,
                2
            ),
            Arguments.of(
                "Edge Case - Empty rule list",
                List.of(),
                null,
                0
            ),
            Arguments.of(
                "Happy Path - Filter by service type",
                List.of(
                    new ServiceRoutingRule(ruleId1, ServiceType.SHIPPING, "PROV1", true, 1, "{}", "{}", null, null)
                ),
                ServiceType.SHIPPING,
                1
            )
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("ruleListScenarios")
    @DisplayName("GET /api/admin/rules - DDT scenarios")
    void listRules_ShouldReturnCorrectData(
            String description,
            List<ServiceRoutingRule> mockRules,
            ServiceType filterType,
            int expectedSize
    ) throws Exception {
        mockAuthentication(adminPrincipal);
        
        when(service.list(filterType)).thenReturn(mockRules);

        var request = get("/api/admin/rules");
        if (filterType != null) {
            request.param("type", filterType.name());
        }

        mockMvc.perform(request)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$.length()").value(expectedSize));

        verify(service, times(1)).list(filterType);
    }

    @Test
    @DisplayName("POST /api/admin/rules - Should create routing rule")
    void createRule_ShouldSucceed() throws Exception {
        mockAuthentication(adminPrincipal);
        UUID ruleId = UUID.randomUUID();
        
        ServiceRoutingRule mockRule = createMockRule(ruleId, ServiceType.SHIPPING, 1);
        when(service.create(eq(ServiceType.SHIPPING), any(), eq(1), eq(true))).thenReturn(mockRule);

        String requestBody = "{\"serviceType\":\"SHIPPING\",\"matchJson\":\"{}\",\"priority\":1,\"enabled\":true}";

        mockMvc.perform(post("/api/admin/rules")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(ruleId.toString()));

        verify(service, times(1)).create(eq(ServiceType.SHIPPING), any(), eq(1), eq(true));
    }

    @Test
    @DisplayName("PUT /api/admin/rules/{id} - Should update routing rule")
    void updateRule_ShouldSucceed() throws Exception {
        mockAuthentication(adminPrincipal);
        UUID ruleId = UUID.randomUUID();
        
        ServiceRoutingRule mockRule = createMockRule(ruleId, ServiceType.PAYMENT, 2);
        when(service.update(eq(ruleId), eq(ServiceType.PAYMENT), any(), eq(2), eq(true)))
            .thenReturn(Optional.of(mockRule));

        String requestBody = "{\"serviceType\":\"PAYMENT\",\"matchJson\":\"{}\",\"priority\":2,\"enabled\":true}";

        mockMvc.perform(put("/api/admin/rules/{id}", ruleId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(ruleId.toString()));

        verify(service, times(1)).update(eq(ruleId), eq(ServiceType.PAYMENT), any(), eq(2), eq(true));
    }

    @Test
    @DisplayName("DELETE /api/admin/rules/{id} - Should delete routing rule")
    void deleteRule_ShouldSucceed() throws Exception {
        mockAuthentication(adminPrincipal);
        UUID ruleId = UUID.randomUUID();
        
        doNothing().when(service).delete(ruleId);

        mockMvc.perform(delete("/api/admin/rules/{id}", ruleId))
            .andExpect(status().isNoContent());

        verify(service, times(1)).delete(ruleId);
    }

    @Test
    @DisplayName("Security - GET /api/admin/rules - Should deny access for customer")
    void listRules_ShouldDenyAccessForCustomer() throws Exception {
        mockAuthentication(customerPrincipal);

        mockMvc.perform(get("/api/admin/rules"))
            .andExpect(status().isForbidden());

        verify(service, never()).list(any());
    }

    @Test
    @DisplayName("Security - POST /api/admin/rules - Should deny access for customer")
    void createRule_ShouldDenyAccessForCustomer() throws Exception {
        mockAuthentication(customerPrincipal);

        mockMvc.perform(post("/api/admin/rules")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"serviceType\":\"SHIPPING\",\"matchJson\":\"{}\",\"priority\":1,\"enabled\":true}"))
            .andExpect(status().isForbidden());

        verify(service, never()).create(any(), any(), anyInt(), anyBoolean());
    }

    @Test
    @DisplayName("Edge Case - Update non-existing rule returns 404")
    void updateRule_ShouldReturn404WhenNotFound() throws Exception {
        mockAuthentication(adminPrincipal);
        UUID ruleId = UUID.randomUUID();
        
        when(service.update(eq(ruleId), any(), any(), anyInt(), anyBoolean()))
            .thenReturn(Optional.empty());

        mockMvc.perform(put("/api/admin/rules/{id}", ruleId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"serviceType\":\"SHIPPING\",\"matchJson\":\"{}\",\"priority\":1,\"enabled\":true}"))
            .andExpect(status().isNotFound());
    }
}
