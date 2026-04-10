package com.atelie.ecommerce.api.subscription;

import com.atelie.ecommerce.application.dto.subscription.SubscriptionPlanRequest;
import com.atelie.ecommerce.application.dto.subscription.SubscriptionPlanResponse;
import com.atelie.ecommerce.application.dto.subscription.SubscriptionPriceCalculateRequest;
import com.atelie.ecommerce.application.service.subscription.SubscriptionPlanService;
import com.atelie.ecommerce.application.service.subscription.SubscriptionPriceCalculator;
import com.atelie.ecommerce.domain.subscription.model.SubscriptionPlan;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanTemplateEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SubscriptionPlanControllerDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SubscriptionPlanService planService;

    @Test
    void getAll_ReturnsAllPlans() throws Exception {
        List<SubscriptionPlan> plans = List.of(createTestPlan());
        when(planService.listAll()).thenReturn(plans);

        mockMvc.perform(get("/api/subscription-plans"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void getActive_ReturnsActivePlans() throws Exception {
        List<SubscriptionPlan> plans = List.of(createTestPlan());
        when(planService.listActive()).thenReturn(plans);

        mockMvc.perform(get("/api/subscription-plans/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void getById_ValidId_ReturnsPlan() throws Exception {
        UUID planId = UUID.randomUUID();
        SubscriptionPlan plan = createTestPlan();
        plan.setId(planId);

        when(planService.getById(planId)).thenReturn(plan);

        mockMvc.perform(get("/api/subscription-plans/" + planId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(planId.toString()));
    }

    @Test
    void calculate_ValidRequest_ReturnsPriceCalculation() throws Exception {
        UUID planId = UUID.randomUUID();
        SubscriptionPlan plan = createTestPlan();
        plan.setId(planId);

        SubscriptionPriceCalculator.PriceBreakdown breakdown = new SubscriptionPriceCalculator.PriceBreakdown(
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(50),
                BigDecimal.valueOf(150),
                BigDecimal.valueOf(15),
                BigDecimal.valueOf(135),
                BigDecimal.valueOf(10),
                BigDecimal.valueOf(125),
                "MONTHLY"
        );

        when(planService.getById(planId)).thenReturn(plan);
        when(planService.calculatePrice(eq(planId), any(), any(), any(), anyBoolean())).thenReturn(breakdown);

        String requestBody = """
            {
                "frequency": "MONTHLY",
                "selectedProducts": [],
                "shippingCost": 10.00,
                "includeShippingInTotal": true,
                "adminPaysShipping": false
            }
            """;

        mockMvc.perform(post("/api/subscription-plans/" + planId + "/calculate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.planId").value(planId.toString()))
                .andExpect(jsonPath("$.finalPrice").value(125.0));
    }

    @Test
    void getTemplates_ValidPlanId_ReturnsTemplates() throws Exception {
        UUID planId = UUID.randomUUID();
        List<SubscriptionPlanTemplateEntity> templates = List.of(new SubscriptionPlanTemplateEntity());

        when(planService.getTemplatesByPlanId(planId)).thenReturn(templates);

        mockMvc.perform(get("/api/subscription-plans/" + planId + "/templates"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    private SubscriptionPlan createTestPlan() {
        return SubscriptionPlan.builder()
                .id(UUID.randomUUID())
                .name("Test Plan")
                .description("Test Description")
                .type("MONTHLY")
                .basePrice(BigDecimal.valueOf(100))
                .minProducts(1)
                .maxProducts(10)
                .active(true)
                .build();
    }
}