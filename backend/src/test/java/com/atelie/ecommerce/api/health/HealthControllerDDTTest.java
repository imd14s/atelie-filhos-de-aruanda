package com.atelie.ecommerce.api.health;

import com.atelie.ecommerce.application.service.health.HealthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class HealthControllerDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private HealthService healthService;

    @Test
    void apiHealth_StatusOk_ReturnsOk() throws Exception {
        when(healthService.getStatus()).thenReturn("OK");

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(content().string("OK"));
    }

    @Test
    void apiHealth_StatusDegraded_ReturnsDegraded() throws Exception {
        when(healthService.getStatus()).thenReturn("DEGRADED");

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(content().string("DEGRADED"));
    }

    @Test
    void apiHealth_StatusDown_ReturnsDown() throws Exception {
        when(healthService.getStatus()).thenReturn("DOWN");

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(content().string("DOWN"));
    }
}