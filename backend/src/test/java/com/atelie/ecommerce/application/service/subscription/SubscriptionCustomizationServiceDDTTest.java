package com.atelie.ecommerce.application.service.subscription;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanTemplateEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionCustomizationRepository;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionPlanRepository;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionPlanTemplateRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SubscriptionCustomizationServiceDDTTest {

    @Mock
    private JpaSubscriptionPlanTemplateRepository templateRepository;

    @Mock
    private JpaSubscriptionCustomizationRepository customizationRepository;

    @Mock
    private JpaSubscriptionPlanRepository planRepository;

    @Mock
    private JpaUserRepository jpaUserRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SubscriptionPriceCalculator priceCalculator;

    @InjectMocks
    private SubscriptionCustomizationService service;

    enum SecurityLevel {
        LOW, MEDIUM, HIGH
    }

    record CalculateScenario(String description, UUID templateId, UUID planId,
            List<UUID> selectedProductIds, String frequency, Integer quantity,
            Integer minProducts, Integer maxProducts, BigDecimal basePrice,
            BigDecimal planBasePrice, String availableFrequencies,
            boolean isValidExpected, String expectedMessageContains,
            SecurityLevel securityLevel, Class<? extends Exception> expectedException) {
    }

    @Nested
    @DisplayName("Cálculo de Personalização - DDT")
    class CalculateBatch {

        @ParameterizedTest(name = "{0}")
        @MethodSource("provideCalculateScenarios")
        void calculate_Scenarios(CalculateScenario scenario) {
            UUID templateId = scenario.templateId() != null ? scenario.templateId() : UUID.randomUUID();
            UUID planId = scenario.planId() != null ? scenario.planId() : UUID.randomUUID();

            if (scenario.expectedException() != null) {
                when(templateRepository.findByPlanIdAndActiveTrueAndIdentifier(planId, templateId))
                        .thenReturn(Optional.empty());
                when(planRepository.findById(planId)).thenReturn(Optional.empty());
                
                assertThrows(scenario.expectedException(), () -> 
                    service.calculate(templateId, planId, scenario.selectedProductIds(),
                        scenario.frequency(), scenario.quantity()));
                return;
            }

            SubscriptionPlanTemplateEntity template = mock(SubscriptionPlanTemplateEntity.class);
            when(template.getMinProducts()).thenReturn(scenario.minProducts());
            when(template.getMaxProducts()).thenReturn(scenario.maxProducts());
            when(template.getBasePrice()).thenReturn(scenario.basePrice());
            when(template.getAvailableFrequencies()).thenReturn(scenario.availableFrequencies());

            when(templateRepository.findByPlanIdAndActiveTrueAndIdentifier(planId, templateId))
                    .thenReturn(Optional.of(template));

            SubscriptionPlanEntity plan = mock(SubscriptionPlanEntity.class);
            when(plan.getId()).thenReturn(planId);
            when(plan.getName()).thenReturn("Plano Teste");
            when(plan.getImageUrl()).thenReturn("http://test.com/image.png");
            when(plan.getBasePrice()).thenReturn(scenario.planBasePrice());

            when(planRepository.findById(planId)).thenReturn(Optional.of(plan));

            if (scenario.selectedProductIds() != null && !scenario.selectedProductIds().isEmpty()) {
                for (UUID productId : scenario.selectedProductIds()) {
                    SubscriptionPlanEntity productPlan = mock(SubscriptionPlanEntity.class);
                    when(productPlan.getBasePrice()).thenReturn(new BigDecimal("50.00"));
                    when(planRepository.findById(productId)).thenReturn(Optional.of(productPlan));
                }
            }

            var result = service.calculate(templateId, planId, scenario.selectedProductIds(),
                    scenario.frequency(), scenario.quantity());

            assertNotNull(result);
            assertEquals(scenario.isValidExpected(), result.getIsValid(),
                    "Validation status mismatch for: " + scenario.description());

            if (scenario.expectedMessageContains() != null && !scenario.expectedMessageContains().isEmpty()) {
                assertTrue(result.getValidationMessage().contains(scenario.expectedMessageContains()),
                        "Message should contain: " + scenario.expectedMessageContains());
            }
        }

        static Stream<CalculateScenario> provideCalculateScenarios() {
            UUID tpl1 = UUID.randomUUID();
            UUID plan1 = UUID.randomUUID();

            return Stream.of(
                new CalculateScenario("T01: [CF] Calcular personalização válida", tpl1, plan1,
                    List.of(UUID.randomUUID(), UUID.randomUUID()), "MONTHLY", 1,
                    1, 5, new BigDecimal("100.00"), new BigDecimal("100.00"), "WEEKLY,BIWEEKLY,MONTHLY",
                    true, "válida", SecurityLevel.LOW, null),
                new CalculateScenario("T02: [FE] Produtos abaixo do mínimo", tpl1, plan1,
                    List.of(), "MONTHLY", 1,
                    2, 5, new BigDecimal("100.00"), new BigDecimal("100.00"), "WEEKLY,BIWEEKLY,MONTHLY",
                    false, "Mínimo de 2", SecurityLevel.LOW, null),
                new CalculateScenario("T03: [FE] Produtos acima do máximo", tpl1, plan1,
                    List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID()), "MONTHLY", 1,
                    1, 5, new BigDecimal("100.00"), new BigDecimal("100.00"), "WEEKLY,BIWEEKLY,MONTHLY",
                    false, "Máximo de 5", SecurityLevel.LOW, null),
                new CalculateScenario("T04: [FE] Template não encontrado", tpl1, plan1,
                    List.of(UUID.randomUUID()), "MONTHLY", 1,
                    1, 5, new BigDecimal("100.00"), new BigDecimal("100.00"), "WEEKLY,BIWEEKLY,MONTHLY",
                    true, "não encontrado", SecurityLevel.LOW, 
                    com.atelie.ecommerce.domain.exception.NotFoundException.class),
                new CalculateScenario("T05: [BC] Frequência inválida (0% desconto)", tpl1, plan1,
                    List.of(UUID.randomUUID()), "DAILY", 1,
                    1, 5, new BigDecimal("100.00"), new BigDecimal("100.00"), "WEEKLY,BIWEEKLY,MONTHLY",
                    true, "válida", SecurityLevel.LOW, null),
                new CalculateScenario("T06: [SI] SQL Injection na frequência", tpl1, plan1,
                    List.of(UUID.randomUUID()), "' OR '1'='1", 1,
                    1, 5, new BigDecimal("100.00"), new BigDecimal("100.00"), "WEEKLY,BIWEEKLY,MONTHLY",
                    true, "válida", SecurityLevel.HIGH, null),
                new CalculateScenario("T07: [CF] Quantidade nula usa padrão 1", tpl1, plan1,
                    List.of(UUID.randomUUID()), "MONTHLY", null,
                    1, 5, new BigDecimal("100.00"), new BigDecimal("100.00"), "WEEKLY,BIWEEKLY,MONTHLY",
                    true, "válida", SecurityLevel.LOW, null),
                new CalculateScenario("T08: [FE] Plano não encontrado", tpl1, plan1,
                    List.of(UUID.randomUUID()), "MONTHLY", 1,
                    1, 5, new BigDecimal("100.00"), new BigDecimal("100.00"), "WEEKLY,BIWEEKLY,MONTHLY",
                    true, "não encontrado", SecurityLevel.LOW,
                    com.atelie.ecommerce.domain.exception.NotFoundException.class));
        }
    }

    record GetTemplatesScenario(String description, UUID planId,
            boolean hasTemplates, int expectedCount, Class<? extends Exception> expectedError) {
    }

    @Nested
    @DisplayName("Busca de Templates - DDT")
    class GetTemplatesBatch {

        @ParameterizedTest(name = "{0}")
        @MethodSource("provideGetTemplatesScenarios")
        void getTemplates_Scenarios(GetTemplatesScenario scenario) {
            if (scenario.hasTemplates()) {
                SubscriptionPlanTemplateEntity template = mock(SubscriptionPlanTemplateEntity.class);
                when(template.getId()).thenReturn(UUID.randomUUID());
                when(template.getMinProducts()).thenReturn(1);
                when(template.getMaxProducts()).thenReturn(5);
                when(template.getAvailableFrequencies()).thenReturn("WEEKLY,MONTHLY");
                when(template.getBasePrice()).thenReturn(new BigDecimal("100.00"));

                when(templateRepository.findByPlanIdAndActiveTrue(scenario.planId()))
                        .thenReturn(List.of(template));
            } else {
                when(templateRepository.findByPlanIdAndActiveTrue(any(UUID.class)))
                        .thenReturn(List.of());
            }

            var result = service.getTemplatesByPlanId(scenario.planId());

            assertNotNull(result);
            assertEquals(scenario.expectedCount(), result.size(),
                    "Expected " + scenario.expectedCount() + " templates but got " + result.size());
        }

        static Stream<GetTemplatesScenario> provideGetTemplatesScenarios() {
            UUID plan1 = UUID.randomUUID();
            
            return Stream.of(
                new GetTemplatesScenario("T01: [CF] Listar templates ativos", plan1, true, 1, null),
                new GetTemplatesScenario("T02: [CF] Lista vazia (sem templates)", plan1, false, 0, null));
        }
    }
}
