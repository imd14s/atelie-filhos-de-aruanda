package com.atelie.ecommerce.api.subscription;

import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionPlanRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.dto.subscription.SubscriptionPlanRequest;
import java.math.BigDecimal;
import java.util.UUID;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class SubscriptionPlanIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JpaSubscriptionPlanRepository planRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        planRepository.deleteAll();
    }

    @Test
    @org.springframework.security.test.context.support.WithMockUser(roles = "ADMIN")
    void getAll_ShouldReturnPlans() throws Exception {
        // Arrange
        SubscriptionPlanEntity plan = SubscriptionPlanEntity.builder()
                .id(UUID.randomUUID())
                .name("Plano Teste")
                .type("FIXED")
                .basePrice(new BigDecimal("99.90"))
                .active(true)
                .build();
        planRepository.save(plan);

        // Act & Assert
        mockMvc.perform(get("/api/subscription-plans"))
                .andDo(org.springframework.test.web.servlet.result.MockMvcResultHandlers.print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Plano Teste"));
    }

    @Test
    @org.springframework.security.test.context.support.WithMockUser(roles = "ADMIN")
    void create_ShouldSucceed() throws Exception {
        // Arrange
        SubscriptionPlanRequest request = SubscriptionPlanRequest.builder()
                .name("Novo Plano")
                .type("FIXED")
                .basePrice(new BigDecimal("150.00"))
                .active(true)
                .frequencyRules(List.of(
                    SubscriptionPlanRequest.FrequencyRuleRequest.builder()
                        .frequency("MONTHLY")
                        .discountPercentage(new BigDecimal("10.0"))
                        .build()
                ))
                .build();

        MockMultipartFile planPart = new MockMultipartFile(
                "plan",
                "",
                MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(request)
        );

        // Act & Assert
        mockMvc.perform(multipart("/api/subscription-plans")
                        .file(planPart))
                .andDo(org.springframework.test.web.servlet.result.MockMvcResultHandlers.print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Novo Plano"))
                .andExpect(jsonPath("$.frequencyRules[0].frequency").value("MONTHLY"));
    }
}
