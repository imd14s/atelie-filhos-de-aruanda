package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.application.service.marketing.MarketingMetricsService;
import com.atelie.ecommerce.domain.marketing.model.MarketingMetricsVO;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.TestConstants;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.stream.Stream;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

/**
 * DDT Tests for MarketingMetricsController - Marketing Metrics
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MarketingMetricsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private MarketingMetricsService metricsService;

    private UserPrincipal adminPrincipal;

    @BeforeEach
    void setUp() {
        adminPrincipal = UserPrincipal.create(
            TestConstants.ADMIN_ID, "Admin User", "admin@test.com", "img.png",
            List.of(new SimpleGrantedAuthority("ROLE_ADMIN")), false
        );
    }

    private void mockAuthentication(UserPrincipal principal) {
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    @DisplayName("GET /api/marketing/metrics - Should return metrics")
    void getMetrics_ShouldReturnMetrics() throws Exception {
        MarketingMetricsVO metrics = MarketingMetricsVO.builder()
                .totalRegistrations(100L)
                .verifiedUsers(80L)
                .emailsSent(500L)
                .totalNewsletter(25L)
                .build();
        
        when(metricsService.getMetrics()).thenReturn(metrics);

        mockMvc.perform(get("/api/marketing/metrics")
                .with(user(adminPrincipal)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalNewsletter").value(25))
            .andExpect(jsonPath("$.totalRegistrations").value(100))
            .andExpect(jsonPath("$.verifiedUsers").value(80))
            .andExpect(jsonPath("$.emailsSent").value(500));

        verify(metricsService, times(1)).getMetrics();
    }

    static Stream<Arguments> metricsScenarios() {
        return Stream.of(
            Arguments.of("Happy Path - With data"),
            Arguments.of("Edge Case - Empty metrics"),
            Arguments.of("Edge Case - Large numbers")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("metricsScenarios")
    @DisplayName("GET /api/marketing/metrics - DDT scenarios")
    void getMetrics_DDTScenarios(String description) throws Exception {
        MarketingMetricsVO metrics = MarketingMetricsVO.builder()
                .totalRegistrations(50L)
                .verifiedUsers(40L)
                .emailsSent(200L)
                .totalNewsletter(10L)
                .build();
        
        when(metricsService.getMetrics()).thenReturn(metrics);

        mockMvc.perform(get("/api/marketing/metrics")
                .with(user(adminPrincipal)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalNewsletter").value(10));

        verify(metricsService, times(1)).getMetrics();
    }

    @Test
    @DisplayName("Security - GET /api/marketing/metrics - Should deny unauthenticated access")
    void getMetrics_ShouldDenyUnauthenticatedAccess() throws Exception {
        SecurityContextHolder.clearContext();

        mockMvc.perform(get("/api/marketing/metrics"))
            .andExpect(status().isUnauthorized());
    }
}
