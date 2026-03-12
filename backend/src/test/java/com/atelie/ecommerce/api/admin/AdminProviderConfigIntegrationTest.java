package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.domain.service.port.ServiceProviderConfigGateway;
import com.atelie.ecommerce.infrastructure.persistence.service.jpa.JpaServiceProviderConfigRepository;
import com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderConfigEntity;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class AdminProviderConfigIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JpaServiceProviderConfigRepository repository;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ServiceProviderConfigGateway gateway;

    private UUID providerId;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        providerId = UUID.randomUUID(); // Assuming no FK constraint for this test as per entity definition or using H2
                                        // loose constraints
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void upsertConfig_ShouldCreateNewVersion() throws Exception {
        // 1. Initial Insert
        java.util.Map<String, Object> req1 = new java.util.HashMap<>();
        req1.put("providerId", providerId);
        req1.put("environment", "PROD");
        req1.put("providerCode", "TEST_PROVIDER"); // Adicionado campo mandatório faltante
        req1.put("configJson", "{\"apiKey\": \"123\"}");

        mockMvc.perform(post("/api/admin/provider-configs")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.configJson").value("{\"apiKey\": \"123\"}"));

        verify(gateway).refresh(); // Verify cache flush

        // 2. Update (Upsert) - Should increment version
        java.util.Map<String, Object> req2 = new java.util.HashMap<>();
        req2.put("providerId", providerId);
        req2.put("environment", "PROD");
        req2.put("providerCode", "TEST_PROVIDER"); // Adicionado campo mandatório faltante
        req2.put("configJson", "{\"apiKey\": \"456\"}");

        mockMvc.perform(post("/api/admin/provider-configs")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.configJson").value("{\"apiKey\": \"456\"}"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getConfig_ShouldReturnLatestVersion() throws Exception {
        // Setup: Insert version 1 and 2 directly
        ServiceProviderConfigEntity v1 = new ServiceProviderConfigEntity();
        v1.setId(UUID.randomUUID());
        v1.setProviderId(providerId);
        v1.setEnvironment("TEST");
        v1.setConfigJson("{\"v\": 1}");
        v1.setVersion(1);
        v1.setUpdatedAt(LocalDateTime.now().minusHours(1));
        repository.save(v1);

        ServiceProviderConfigEntity v2 = new ServiceProviderConfigEntity();
        v2.setId(UUID.randomUUID());
        v2.setProviderId(providerId);
        v2.setEnvironment("TEST");
        v2.setConfigJson("{\"v\": 2}");
        v2.setVersion(2);
        v2.setUpdatedAt(LocalDateTime.now());
        repository.save(v2);

        // Act & Assert
        mockMvc.perform(get("/api/admin/provider-configs/{providerId}/{env}", providerId, "TEST"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.configJson").value("{\"v\": 2}"));
    }
}
