package com.atelie.ecommerce.application.service.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;

import com.atelie.ecommerce.domain.config.SystemConfig;
import com.atelie.ecommerce.domain.config.SystemConfigGateway;

import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("DDT: Testes para DynamicConfigService na nova camada application.service.config")
public class DynamicConfigServiceDDTTest {

    @Autowired
    private DynamicConfigService configService;

    @MockBean
    private SystemConfigGateway systemConfigGateway;

    private record ConfigScenario(
            String description,
            String key,
            String dbValue,
            Object expectedResult,
            Class<? extends Exception> expectedException
    ) {}

    private static Stream<Arguments> provideConfigScenarios() {
        return Stream.of(
            Arguments.of(new ConfigScenario(
                    "Sucesso: Valor encontrado no banco",
                    "APP_NAME", "MyApp", "MyApp", null
            )),
            Arguments.of(new ConfigScenario(
                    "Sucesso: Retorna null quando não encontrado",
                    "NON_EXISTENT_KEY", null, null, null
            )),
            Arguments.of(new ConfigScenario(
                    "Erro: requireString com chave ausente",
                    "MISSING_REQUIRED", null, null, IllegalStateException.class
            )),
            Arguments.of(new ConfigScenario(
                    "Sucesso: get com valor default",
                    "UNKNOWN", null, "default_value", null
            )),
            Arguments.of(new ConfigScenario(
                    "Sucesso: getLong com parsing",
                    "TIMEOUT_MS", "5000", 5000L, null
            )),
            Arguments.of(new ConfigScenario(
                    "Sucesso: getBoolean com parsing true",
                    "ENABLED_FEATURE", "true", true, null
            ))
        );
    }

    @ParameterizedTest(name = "{index} - {0}")
    @MethodSource("provideConfigScenarios")
    @DisplayName("Teste DDT: Validar cenários de configuração")
    void configService_DDT(ConfigScenario scenario) {
        when(systemConfigGateway.findByKey(scenario.key()))
                .thenReturn(Optional.ofNullable(scenario.dbValue())
                        .map(v -> new SystemConfig(scenario.key(), v)));

        if (scenario.expectedException() != null) {
            assertThatThrownBy(() -> configService.requireString(scenario.key()))
                    .isInstanceOf(scenario.expectedException());
        } else if (scenario.expectedResult() instanceof Long) {
            long result = configService.getLong(scenario.key(), 0L);
            assertThat(result).isEqualTo(scenario.expectedResult());
        } else if (scenario.expectedResult() instanceof Boolean) {
            boolean result = configService.getBoolean(scenario.key(), false);
            assertThat(result).isEqualTo(scenario.expectedResult());
        } else if (scenario.dbValue() == null && scenario.expectedResult() != null) {
            // Caso de valor default (get com default)
            String result = configService.get(scenario.key(), scenario.expectedResult().toString());
            assertThat(result).isEqualTo(scenario.expectedResult());
        } else {
            String result = configService.getString(scenario.key());
            assertThat(result).isEqualTo(scenario.expectedResult());
        }
    }

    @Test
    @DisplayName("Teste de Segurança: Script injection no valor")
    void configService_SecurityXSS() {
        String maliciousValue = "<script>alert('xss')</script>";
        when(systemConfigGateway.findByKey("CONFIG_KEY"))
                .thenReturn(Optional.of(new SystemConfig("CONFIG_KEY", maliciousValue)));

        String result = configService.getString("CONFIG_KEY");
        assertThat(result).isEqualTo(maliciousValue);
        assertThat(configService.containsKey("CONFIG_KEY")).isTrue();
    }
}