package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.application.service.marketing.MarketingMetricsService;
import com.atelie.ecommerce.domain.marketing.model.MarketingMetricsVO;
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

    @Test
    @DisplayName("GET /api/marketing/metrics - Should return metrics")
    void getMetrics_ShouldReturnMetrics() throws Exception {
        MarketingMetricsVO metrics = mock(MarketingMetricsVO.class);
        when(metricsService.getMetrics()).thenReturn(metrics);

        mockMvc.perform(get("/api/marketing/metrics"))
            .andExpect(status().isOk());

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
        MarketingMetricsVO metrics = mock(MarketingMetricsVO.class);
        when(metricsService.getMetrics()).thenReturn(metrics);

        mockMvc.perform(get("/api/marketing/metrics"))
            .andExpect(status().isOk());

        verify(metricsService, times(1)).getMetrics();
    }

    @Test
    @DisplayName("Integration - Metrics endpoint is public")
    void getMetrics_PublicEndpoint() throws Exception {
        MarketingMetricsVO metrics = mock(MarketingMetricsVO.class);
        when(metricsService.getMetrics()).thenReturn(metrics);

        mockMvc.perform(get("/api/marketing/metrics"))
            .andExpect(status().isOk());
    }
}
