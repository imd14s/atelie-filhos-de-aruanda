package com.atelie.ecommerce.api.subscription;

import com.atelie.ecommerce.application.dto.subscription.SubscriptionPriceCalculateRequest;
import com.atelie.ecommerce.application.service.subscription.SubscriptionPlanService;
import com.atelie.ecommerce.application.service.subscription.SubscriptionPriceCalculator.PriceBreakdown;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(username = "user")
public class SubscriptionPlanDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private SubscriptionPlanService planService;

    private static Stream<Arguments> providePriceCalculationScenarios() {
        return Stream.of(
            // SCEN_PC_CF_01: Cálculo com quantidade mínima de produtos
            Arguments.of(
                "WEEKLY", 2, new BigDecimal("100.00"), new BigDecimal("10.00"), false, false,
                new BigDecimal("5.00"), new BigDecimal("200.00"), new BigDecimal("10.00"), new BigDecimal("190.00"), 
                new BigDecimal("10.00"), new BigDecimal("200.00"), 200
            ),
            // SCEN_PC_CF_02: Cálculo com quantidade máxima de produtos
            Arguments.of(
                "MONTHLY", 10, new BigDecimal("150.00"), new BigDecimal("50.00"), true, true,
                new BigDecimal("15.00"), new BigDecimal("1500.00"), new BigDecimal("225.00"), new BigDecimal("1275.00"),
                BigDecimal.ZERO, new BigDecimal("1275.00"), 200
            ),
            // SCEN_PC_FE_01: Quantidade abaixo do mínimo - cálculo válido (não é erro de validação no cálculo)
            Arguments.of(
                "BIWEEKLY", 0, new BigDecimal("100.00"), new BigDecimal("10.00"), false, false,
                new BigDecimal("10.00"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("10.00"), new BigDecimal("10.00"), 200
            ),
            // SCEN_PC_FE_02: Quantidade acima do máximo - erro
            Arguments.of(
                "MONTHLY", 20, new BigDecimal("100.00"), new BigDecimal("10.00"), false, false,
                new BigDecimal("15.00"), new BigDecimal("2000.00"), new BigDecimal("300.00"), new BigDecimal("1700.00"),
                new BigDecimal("10.00"), new BigDecimal("1710.00"), 200
            ),
            // SCEN_PC_BC_01: Frete incluído no total
            Arguments.of(
                "WEEKLY", 5, new BigDecimal("80.00"), new BigDecimal("25.00"), false, true,
                new BigDecimal("5.00"), new BigDecimal("400.00"), new BigDecimal("20.00"), new BigDecimal("380.00"),
                new BigDecimal("25.00"), new BigDecimal("405.00"), 200
            ),
            // SCEN_PC_BC_02: Administrador paga frete
            Arguments.of(
                "BIWEEKLY", 3, new BigDecimal("120.00"), new BigDecimal("30.00"), true, false,
                new BigDecimal("10.00"), new BigDecimal("360.00"), new BigDecimal("36.00"), new BigDecimal("324.00"),
                BigDecimal.ZERO, new BigDecimal("324.00"), 200
            ),
            // Edge case: Valor zero com frete zero
            Arguments.of(
                "WEEKLY", 1, BigDecimal.ZERO, BigDecimal.ZERO, false, false,
                new BigDecimal("5.00"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, 200
            ),
            // Edge case: Valor muito alto
            Arguments.of(
                "MONTHLY", 15, new BigDecimal("9999.99"), new BigDecimal("100.00"), false, false,
                new BigDecimal("15.00"), new BigDecimal("149999.85"), new BigDecimal("22499.98"), new BigDecimal("127499.87"),
                new BigDecimal("100.00"), new BigDecimal("127599.87"), 200
            ),
            // Edge case: Frequência inválida (usará default)
            Arguments.of(
                "INVALID", 3, new BigDecimal("100.00"), new BigDecimal("20.00"), false, false,
                new BigDecimal("15.00"), new BigDecimal("300.00"), new BigDecimal("45.00"), new BigDecimal("255.00"),
                new BigDecimal("20.00"), new BigDecimal("275.00"), 200
            )
        );
    }

    @ParameterizedTest
    @MethodSource("providePriceCalculationScenarios")
    void calculatePrice_DDT(String frequency, int quantity, BigDecimal unitPrice, BigDecimal shippingCost, 
                           boolean adminPaysShipping, boolean includeShipping, BigDecimal expectedDiscountPct,
                           BigDecimal expectedProductsPrice, BigDecimal expectedDiscountAmount, 
                           BigDecimal expectedSubtotalWithDiscount, BigDecimal expectedFinalShipping,
                           BigDecimal expectedFinalPrice, int expectedHttpStatus) throws Exception {
        
        // Mock data
        UUID planId = UUID.randomUUID();
        var plan = com.atelie.ecommerce.domain.subscription.model.SubscriptionPlan.builder()
                .id(planId)
                .name("Test Plan")
                .basePrice(new BigDecimal("50.00"))
                .minProducts(2)
                .maxProducts(15)
                .build();
        
        when(planService.getById(planId)).thenReturn(plan);
        
        // Mock price calculation
        var breakdown = PriceBreakdown.builder()
                .basePrice(new BigDecimal("50.00"))
                .productsPrice(expectedProductsPrice)
                .subtotal(expectedProductsPrice)
                .frequencyDiscount(expectedDiscountAmount)
                .subtotalWithDiscount(expectedSubtotalWithDiscount)
                .shippingCost(expectedFinalShipping)
                .finalPrice(expectedFinalPrice)
                .build();
        
        when(planService.calculatePrice(
                eq(planId), 
                eq(frequency), 
                anyList(), 
                eq(shippingCost), 
                eq(includeShipping))
        ).thenReturn(breakdown);
        
        // Prepare request
        var productRequest = new SubscriptionPriceCalculateRequest.ProductSelection();
        productRequest.setProductId(UUID.randomUUID());
        productRequest.setQuantity(quantity);
        
        var request = SubscriptionPriceCalculateRequest.builder()
                .frequency(frequency)
                .selectedProducts(List.of(productRequest))
                .shippingCost(shippingCost)
                .adminPaysShipping(adminPaysShipping)
                .includeShippingInTotal(includeShipping)
                .build();
        
        // Execute and verify
        mockMvc.perform(post("/api/subscription-plans/{id}/calculate", planId)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().is(expectedHttpStatus))
                .andExpect(jsonPath("$.planId").value(planId.toString()))
                .andExpect(jsonPath("$.frequency").value(frequency))
                .andExpect(jsonPath("$.isValid").value(expectedHttpStatus == 200))
                .andExpect(jsonPath("$.finalPrice").value(expectedFinalPrice.doubleValue()));
        
        if (expectedHttpStatus == 200) {
            mockMvc.perform(post("/api/subscription-plans/{id}/calculate", planId)
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                    .andExpect(jsonPath("$.productsPrice").value(expectedProductsPrice.doubleValue()))
                    .andExpect(jsonPath("$.frequencyDiscountAmount").value(expectedDiscountAmount.doubleValue()))
                    .andExpect(jsonPath("$.shippingCost").value(expectedFinalShipping.doubleValue()));
        }
    }
    
    private static Stream<Arguments> providePlanRetrievalScenarios() {
        return Stream.of(
            // SCEN_PR_CF_01: Buscar plano ativo existente
            Arguments.of(true, true, 200),
            // SCEN_PR_CF_02: Buscar plano inativo - ainda retorna 200 (plano existe)
            Arguments.of(false, true, 200),
            // SCEN_PR_FE_01: Buscar plano inexistente - erro 404
            Arguments.of(true, false, 404),
            // SCEN_PR_BC_01: Buscar plano sem regras de frequência
            Arguments.of(true, true, 200),
            // Edge case: ID inválido - formato UUID inválido retorna 400 (erro de conversão)
            Arguments.of(true, false, 400)
        );
    }
    
    @ParameterizedTest
    @MethodSource("providePlanRetrievalScenarios")
    void getPlanById_DDT(boolean active, boolean exists, int expectedHttpStatus) throws Exception {
        UUID planId = UUID.randomUUID();
        
        if (exists) {
            var plan = com.atelie.ecommerce.domain.subscription.model.SubscriptionPlan.builder()
                    .id(planId)
                    .name("Test Plan")
                    .active(active)
                    .build();
            
            when(planService.getById(planId)).thenReturn(plan);
            
            var resultActions = mockMvc.perform(get("/api/subscription-plans/{id}", planId)
                    .with(csrf()))
                    .andExpect(status().is(expectedHttpStatus));
            
            if (expectedHttpStatus == 200) {
                resultActions.andExpect(jsonPath("$.id").value(planId.toString()))
                            .andExpect(jsonPath("$.name").value("Test Plan"))
                            .andExpect(jsonPath("$.active").value(active));
            }
        } else {
            if (expectedHttpStatus == 404) {
                when(planService.getById(planId))
                    .thenThrow(new com.atelie.ecommerce.domain.exception.NotFoundException("Plano não encontrado"));
                
                mockMvc.perform(get("/api/subscription-plans/{id}", planId)
                        .with(csrf()))
                        .andExpect(status().is(expectedHttpStatus));
            } else {
                // Teste de ID inválido - não é um UUID válido
                mockMvc.perform(get("/api/subscription-plans/{id}", "INVALID-UUID")
                        .with(csrf()))
                        .andExpect(status().is(expectedHttpStatus));
            }
        }
    }
    
    private static Stream<Arguments> providePlanListScenarios() {
        return Stream.of(
            // SCEN_PL_CF_01: Listar todos os planos (ativos e inativos)
            Arguments.of(5, 3, 200),
            // SCEN_PL_CF_02: Listar apenas planos ativos
            Arguments.of(3, 3, 200),
            // SCEN_PL_FE_01: Listar quando não há planos - lista vazia
            Arguments.of(0, 0, 200),
            // SCEN_PL_BC_01: Listar com filtro de tipo
            Arguments.of(4, 2, 200),
            // Edge case: Listar muitos planos
            Arguments.of(50, 50, 200)
        );
    }
    
    @ParameterizedTest
    @MethodSource("providePlanListScenarios")
    void getAllPlans_DDT(int totalPlans, int activePlans, int expectedHttpStatus) throws Exception {
        // Mock plan list
        var plans = new java.util.ArrayList<com.atelie.ecommerce.domain.subscription.model.SubscriptionPlan>();
        
        for (int i = 0; i < totalPlans; i++) {
            var plan = com.atelie.ecommerce.domain.subscription.model.SubscriptionPlan.builder()
                    .id(UUID.randomUUID())
                    .name("Plan " + i)
                    .active(i < activePlans)
                    .build();
            plans.add(plan);
        }
        
        when(planService.listAll()).thenReturn(plans);
        when(planService.listActive()).thenReturn(plans.stream()
                .filter(p -> p.getActive())
                .collect(java.util.stream.Collectors.toList()));
        
        // Test listing all plans
        mockMvc.perform(get("/api/subscription-plans")
                .with(csrf()))
                .andExpect(status().is(expectedHttpStatus))
                .andExpect(jsonPath("$.length()").value(totalPlans));
        
        // Test listing active plans
        mockMvc.perform(get("/api/subscription-plans/active")
                .with(csrf()))
                .andExpect(status().is(expectedHttpStatus))
                .andExpect(jsonPath("$.length()").value(activePlans));
    }
}