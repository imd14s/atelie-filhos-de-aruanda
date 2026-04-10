package com.atelie.ecommerce.api.config;

import com.atelie.ecommerce.application.dto.config.AiConfigRequest;
import com.atelie.ecommerce.application.dto.config.AiConfigResponse;
import com.atelie.ecommerce.application.service.config.AiConfigService;
import com.atelie.ecommerce.domain.config.model.AiConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("[DDT] AiConfigController - Integration Tests")
class AiConfigControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AiConfigService aiConfigService;

    private AiConfig testConfig;

    @BeforeEach
    void setUp() {
        testConfig = AiConfig.builder()
            .id(UUID.randomUUID())
            .nomeIa("Gemini")
            .prePrompt("You are a helpful assistant")
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[CF] Get all configs should return list of configs")
    void getAll_ShouldReturnAllConfigs() throws Exception {
        List<AiConfig> configs = List.of(testConfig);
        when(aiConfigService.getAllConfigs()).thenReturn(configs);

        mockMvc.perform(get("/api/configs/ai"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$[0].nomeIa").value("Gemini"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[CF] Get config by name should return config when exists")
    void getByName_ExistingName_ShouldReturnConfig() throws Exception {
        when(aiConfigService.getConfigByName("Gemini")).thenReturn(Optional.of(testConfig));

        mockMvc.perform(get("/api/configs/ai/Gemini"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.nomeIa").value("Gemini"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[CF] Get config by name should return 404 when not exists")
    void getByName_NonExistingName_ShouldReturn404() throws Exception {
        when(aiConfigService.getConfigByName("NonExistent")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/configs/ai/NonExistent"))
            .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[CF] Save new config should create and return config")
    void save_NewConfig_ShouldCreateAndReturn() throws Exception {
        AiConfigRequest request = new AiConfigRequest();
        request.setNomeIa("GPT-4");
        request.setPrePrompt("You are a creative writer");

        AiConfig savedConfig = AiConfig.builder()
            .id(UUID.randomUUID())
            .nomeIa("GPT-4")
            .prePrompt("You are a creative writer")
            .createdAt(LocalDateTime.now())
            .build();

        when(aiConfigService.saveConfig(any(AiConfig.class))).thenReturn(savedConfig);

        mockMvc.perform(post("/api/configs/ai")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.nomeIa").value("GPT-4"));
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("[SA] Customer cannot access AI configs")
    void getAll_CustomerRole_ShouldFail() throws Exception {
        mockMvc.perform(get("/api/configs/ai"))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    @DisplayName("[SA] Customer cannot create AI config")
    void save_CustomerRole_ShouldFail() throws Exception {
        AiConfigRequest request = new AiConfigRequest();
        request.setNomeIa("Test");
        request.setPrePrompt("Test prompt");

        mockMvc.perform(post("/api/configs/ai")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("[SA] Unauthenticated user cannot access AI configs")
    void getAll_Unauthenticated_ShouldFail() throws Exception {
        mockMvc.perform(get("/api/configs/ai"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("[BC] Empty list should return empty array")
    void getAll_EmptyList_ShouldReturnEmptyArray() throws Exception {
        when(aiConfigService.getAllConfigs()).thenReturn(List.of());

        mockMvc.perform(get("/api/configs/ai"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$").isEmpty());
    }
}