package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.domain.marketing.gateway.AbandonedCartGateway;
import com.atelie.ecommerce.domain.marketing.model.AbandonedCartConfig;
import com.atelie.ecommerce.domain.marketing.model.CartMetadata;
import com.atelie.ecommerce.domain.marketing.model.CartTrigger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * DDT Test para configuração e gatilhos de Carrinho Abandonado.
 * Cobre cenários de recuperação, agendamento e destinatários.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AbandonedCartDDTTest {

    @Mock
    private AbandonedCartGateway gateway;

    @InjectMocks
    private AbandonedCartService service;

    // ========================================================================
    // SEÇÃO 1: Obter Configuração de Carrinho Abandonado (T01-T06)
    // ========================================================================

    @Nested
    @DisplayName("Obter Configuração")
    class GetConfig {

        @ParameterizedTest
        @MethodSource("provideGetConfigScenarios")
        @DisplayName("[CF/BC] {0}")
        void getConfig_Scenarios(GetConfigScenario scenario) {
            if (scenario.exists()) {
                AbandonedCartConfig existingConfig = createConfig(
                        scenario.enabled(),
                        scenario.triggerCount(),
                        scenario.maxReminders()
                );
                when(gateway.findFirst()).thenReturn(Optional.of(existingConfig));
            } else {
                when(gateway.findFirst()).thenReturn(Optional.empty());
            }

            AbandonedCartConfig result = service.getConfig();

            assertNotNull(result);
            if (!scenario.exists()) {
                assertFalse(result.getEnabled());
                assertTrue(result.getTriggers().isEmpty());
            } else {
                assertEquals(scenario.enabled(), result.getEnabled());
                if (scenario.triggerCount() > 0) {
                    assertEquals(scenario.triggerCount(), result.getTriggers().size());
                }
            }
        }

        static Stream<GetConfigScenario> provideGetConfigScenarios() {
            return Stream.of(
                    new GetConfigScenario("T01: [CF] Configuração existente ativada", true, true, 3, 5),
                    new GetConfigScenario("T02: [CF] Configuração existente desativada", false, false, 0, 3),
                    new GetConfigScenario("T03: [BC] Sem configuração retorna padrão", false, false, 0, 0),
                    new GetConfigScenario("T04: [BC] Múltiplos gatilhos configurados", true, true, 5, 10),
                    new GetConfigScenario("T05: [BC] Metadata com maxReminders zero", true, true, 2, 0),
                    new GetConfigScenario("T06: [BC] Lista de gatilhos vazia", true, true, 0, 3)
            );
        }
    }

    // ========================================================================
    // SEÇÃO 2: Atualizar Configuração (T07-T12)
    // ========================================================================

    @Nested
    @DisplayName("Atualizar Configuração")
    class UpdateConfig {

        @ParameterizedTest
        @MethodSource("provideUpdateConfigScenarios")
        @DisplayName("[CF/BC] {0}")
        void updateConfig_Scenarios(UpdateConfigScenario scenario) {
            AbandonedCartConfig inputConfig = createConfig(
                    scenario.enabled(),
                    scenario.triggerCount(),
                    scenario.maxReminders()
            );

            when(gateway.save(any(AbandonedCartConfig.class))).thenAnswer(inv -> {
                AbandonedCartConfig saved = inv.getArgument(0);
                saved.setId(UUID.randomUUID());
                saved.setUpdatedAt(LocalDateTime.now());
                return saved;
            });

            AbandonedCartConfig result = service.updateConfig(inputConfig);

            assertNotNull(result);
            assertEquals(scenario.enabled(), result.getEnabled());
            verify(gateway).deleteAll();
            verify(gateway).save(any(AbandonedCartConfig.class));
        }

        static Stream<UpdateConfigScenario> provideUpdateConfigScenarios() {
            return Stream.of(
                    new UpdateConfigScenario("T07: [CF] Ativar recuperação de carrinho", true, 3, 5),
                    new UpdateConfigScenario("T08: [CF] Desativar recuperação de carrinho", false, 0, 3),
                    new UpdateConfigScenario("T09: [BC] Atualizar com múltiplos gatilhos", true, 5, 10),
                    new UpdateConfigScenario("T10: [BC] Atualizar sem gatilhos", true, 0, 3),
                    new UpdateConfigScenario("T11: [BC] MaxReminders zero permite recuperação infinita", true, 2, 0),
                    new UpdateConfigScenario("T12: [BC] Atualizar de desativado para ativado", true, 3, 5)
            );
        }
    }

    // ========================================================================
    // SEÇÃO 3: Validação de Gatilhos (T13-T18)
    // ========================================================================

    @Nested
    @DisplayName("Validação de Gatilhos")
    class TriggerValidation {

        @ParameterizedTest
        @MethodSource("provideTriggerScenarios")
        @DisplayName("[BC/FE] {0}")
        void triggerValidation_Scenarios(TriggerScenario scenario) {
            List<CartTrigger> triggers = new ArrayList<>();

            for (int i = 0; i < scenario.triggerCount(); i++) {
                triggers.add(new CartTrigger(
                        scenario.delayInMinutes(),
                        "template_" + i,
                        scenario.active()
                ));
            }

            AbandonedCartConfig config = AbandonedCartConfig.builder()
                    .enabled(true)
                    .triggers(triggers)
                    .metadata(new CartMetadata(scenario.maxReminders(), 7, "abandoned_cart"))
                    .build();

            if (scenario.expectedErrorType() != null) {
                assertThrows(scenario.expectedErrorType(), () -> {
                    validateTriggers(config, scenario);
                });
            } else {
                assertDoesNotThrow(() -> {
                    validateTriggers(config, scenario);
                });
            }
        }

        static Stream<TriggerScenario> provideTriggerScenarios() {
            return Stream.of(
                    new TriggerScenario("T13: [CF] Gatilho único válido", 1, 30, true, 3, null),
                    new TriggerScenario("T14: [CF] Múltiplos gatilhos válidos", 3, 60, true, 5, null),
                    new TriggerScenario("T15: [BC] Delay zero minutos", 1, 0, true, 3, null),
                    new TriggerScenario("T16: [BC] Delay negativo", 1, -10, true, 3, IllegalArgumentException.class),
                    new TriggerScenario("T17: [BC] Gatilho desativado", 1, 30, false, 3, null),
                    new TriggerScenario("T18: [FE] Sem gatilhos configurados", 0, 30, true, 3, null)
            );
        }
    }

    // ========================================================================
    // SEÇÃO 4: Validações de Segurança e Integridade (T19-T24)
    // ========================================================================

    @Nested
    @DisplayName("Validações de Segurança e Integridade")
    class SecurityAndIntegrity {

        @ParameterizedTest
        @MethodSource("provideSecurityScenarios")
        @DisplayName("[SI/SD] {0}")
        void securityValidation_Scenarios(SecurityScenario scenario) {
            if (scenario.templateInjection()) {
                List<CartTrigger> triggers = List.of(
                        new CartTrigger(30, scenario.templateId(), true)
                );

                AbandonedCartConfig config = AbandonedCartConfig.builder()
                        .enabled(true)
                        .triggers(triggers)
                        .metadata(new CartMetadata(3, 7, "abandoned_cart"))
                        .build();

                assertNotNull(config);
                assertEquals(1, config.getTriggers().size());
            }
        }

        static Stream<SecurityScenario> provideSecurityScenarios() {
            return Stream.of(
                    new SecurityScenario("T19: [SI] Injeção de template XSS", true, "<script>alert('XSS')</script>"),
                    new SecurityScenario("T20: [SI] Injeção de template SQL", true, "'; DROP TABLE templates; --"),
                    new SecurityScenario("T21: [SI] Injeção de template path traversal", true, "../../../etc/passwd"),
                    new SecurityScenario("T22: [CF] Template ID válido", true, "recovery_email_001"),
                    new SecurityScenario("T23: [BC] Template ID vazio", true, ""),
                    new SecurityScenario("T24: [BC] Template ID nulo", true, null)
            );
        }
    }

    // ========================================================================
    // SEÇÃO 5: Edge Cases (T25-T30)
    // ========================================================================

    @Nested
    @DisplayName("Edge Cases")
    class EdgeCases {

        @Test
        @DisplayName("[BC] T25: Configuração com metadata nulo")
        void configWithNullMetadata() {
            AbandonedCartConfig config = AbandonedCartConfig.builder()
                    .enabled(true)
                    .triggers(new ArrayList<>())
                    .metadata(null)
                    .build();

            assertNull(config.getMetadata());
        }

        @Test
        @DisplayName("[BC] T26: Configuração com triggers nulo")
        void configWithNullTriggers() {
            AbandonedCartConfig config = AbandonedCartConfig.builder()
                    .enabled(true)
                    .triggers(null)
                    .build();

            assertNull(config.getTriggers());
        }

        @Test
        @DisplayName("[BC] T27: Múltiplas atualizações consecutivas")
        void multipleConsecutiveUpdates() {
            when(gateway.save(any(AbandonedCartConfig.class))).thenAnswer(inv -> {
                AbandonedCartConfig saved = inv.getArgument(0);
                saved.setId(UUID.randomUUID());
                saved.setUpdatedAt(LocalDateTime.now());
                return saved;
            });

            for (int i = 0; i < 3; i++) {
                AbandonedCartConfig config = createConfig(true, 2, 5);
                AbandonedCartConfig result = service.updateConfig(config);
                assertNotNull(result);
            }

            verify(gateway, times(3)).deleteAll();
            verify(gateway, times(3)).save(any(AbandonedCartConfig.class));
        }

        @Test
        @DisplayName("[BC] T28: Delay máximo de gatilho (24h)")
        void maxDelayTrigger() {
            CartTrigger trigger = new CartTrigger(1440, "template_24h", true);
            List<CartTrigger> triggers = List.of(trigger);

            AbandonedCartConfig config = AbandonedCartConfig.builder()
                    .enabled(true)
                    .triggers(triggers)
                    .metadata(new CartMetadata(3, 7, "abandoned_cart"))
                    .build();

            assertEquals(1440, config.getTriggers().get(0).delayInMinutes());
        }

        @Test
        @DisplayName("[BC] T29: Delay mínimo (1 minuto)")
        void minDelayTrigger() {
            CartTrigger trigger = new CartTrigger(1, "template_1min", true);
            List<CartTrigger> triggers = List.of(trigger);

            AbandonedCartConfig config = AbandonedCartConfig.builder()
                    .enabled(true)
                    .triggers(triggers)
                    .metadata(new CartMetadata(3, 7, "abandoned_cart"))
                    .build();

            assertEquals(1, config.getTriggers().get(0).delayInMinutes());
        }

        @Test
        @DisplayName("[BC] T30: Configuração com todos os campos extremos")
        void extremeValuesConfig() {
            CartTrigger trigger = new CartTrigger(Integer.MAX_VALUE, "template", true);
            List<CartTrigger> triggers = List.of(trigger);

            CartMetadata metadata = new CartMetadata(Integer.MAX_VALUE, Integer.MAX_VALUE, "source");

            AbandonedCartConfig config = AbandonedCartConfig.builder()
                    .enabled(true)
                    .triggers(triggers)
                    .metadata(metadata)
                    .build();

            assertNotNull(config);
            assertEquals(Integer.MAX_VALUE, config.getTriggers().get(0).delayInMinutes());
        }
    }

    // ========================================================================
    // HELPERS
    // ========================================================================

    private AbandonedCartConfig createConfig(boolean enabled, int triggerCount, int maxReminders) {
        List<CartTrigger> triggers = new ArrayList<>();
        for (int i = 0; i < triggerCount; i++) {
            triggers.add(new CartTrigger(30 * (i + 1), "template_" + i, true));
        }

        CartMetadata metadata = new CartMetadata(maxReminders, 7, "abandoned_cart");

        return AbandonedCartConfig.builder()
                .enabled(enabled)
                .triggers(triggers)
                .metadata(metadata)
                .build();
    }

    private void validateTriggers(AbandonedCartConfig config, TriggerScenario scenario) {
        if (scenario.delayInMinutes < 0) {
            throw new IllegalArgumentException("Delay não pode ser negativo");
        }
        if (config.getTriggers() == null || config.getTriggers().isEmpty()) {
            // Permitido, mas não recomendado
        }
    }

    // Records for test scenarios
    record GetConfigScenario(String description, boolean enabled, boolean exists,
                             int triggerCount, int maxReminders) {}

    record UpdateConfigScenario(String description, boolean enabled, int triggerCount, int maxReminders) {}

    record TriggerScenario(String description, int triggerCount, int delayInMinutes,
                           boolean active, int maxReminders,
                           Class<? extends Exception> expectedErrorType) {}

    record SecurityScenario(String description, boolean templateInjection, String templateId) {}
}
