package com.atelie.ecommerce.application.service.config;

import com.atelie.ecommerce.application.service.config.dto.AnalyticsConfigResponse;
import com.atelie.ecommerce.application.service.config.dto.MercadoPagoConfigResponse;
import com.atelie.ecommerce.domain.config.SystemConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@DisplayName("DDT: PublicConfigService - Fonte da Verdade")
class PublicConfigServiceDDTTest {

    private PublicConfigService service;

    @Mock
    private com.atelie.ecommerce.application.service.config.SystemConfigService systemConfigService;

    @Mock
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        service = new PublicConfigService(systemConfigService, objectMapper);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("provideAnalyticsScenarios")
    void getAnalyticsConfig_Scenarios(AnalyticsScenario scenario) {
        when(systemConfigService.getAllCurrentSystemConfigsAsList())
                .thenReturn(scenario.systemConfigs());

        AnalyticsConfigResponse response = service.getAnalyticsConfig();
        
        assertEquals(scenario.ga4Enabled(), response.ga4Enabled());
        assertEquals(scenario.ga4MeasurementId(), response.ga4MeasurementId());
        assertEquals(scenario.adsEnabled(), response.adsEnabled());
        assertEquals(scenario.adsConversionId(), response.adsConversionId());
    }

    static Stream<Arguments> provideAnalyticsScenarios() {
        return Stream.of(
            Arguments.of(new AnalyticsScenario(
                "T01: Analytics Totalmente Habilitado",
                List.of(
                    new SystemConfig("GA4_ENABLED", "true"),
                    new SystemConfig("GA4_MEASUREMENT_ID", "G-123"),
                    new SystemConfig("ADS_ENABLED", "true"),
                    new SystemConfig("ADS_CONVERSION_ID", "AW-456")
                ),
                true, "G-123", true, "AW-456"
            )),
            Arguments.of(new AnalyticsScenario(
                "T02: Analytics Totalmente Desabilitado (Valores Falsos)",
                List.of(
                    new SystemConfig("GA4_ENABLED", "false"),
                    new SystemConfig("ADS_ENABLED", "false")
                ),
                false, null, false, null
            )),
            Arguments.of(new AnalyticsScenario(
                "T03: Analytics Desabilitado (Configs Vazias)",
                List.of(),
                false, null, false, null
            ))
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("provideMPScenarios")
    void getMercadoPagoPublicKey_Scenarios(MPScenario scenario) {
        // Injetando valores via ReflectionTestUtils (Spring @Value)
        ReflectionTestUtils.setField(service, "mode", scenario.mode());
        ReflectionTestUtils.setField(service, "sandboxPublicKey", scenario.sandboxKey());
        ReflectionTestUtils.setField(service, "productionPublicKey", scenario.productionKey());

        MercadoPagoConfigResponse response = service.getMercadoPagoPublicKey();

        assertEquals(scenario.expectedDisabled(), response.disabled());
        assertEquals(scenario.expectedKey(), response.publicKey());
    }

    static Stream<Arguments> provideMPScenarios() {
        return Stream.of(
            Arguments.of(new MPScenario(
                "T04: MP Produção Ativo",
                "production", "SB-OLD", "PK-PROD-123",
                false, "PK-PROD-123"
            )),
            Arguments.of(new MPScenario(
                "T05: MP Sandbox Ativo",
                "sandbox", "PK-SAND-456", "PK-PROD-OLD",
                false, "PK-SAND-456"
            )),
            Arguments.of(new MPScenario(
                "T06: MP Produção mas Chave Vazia (Disabled)",
                "production", "PK-SAND-456", "  ",
                true, null
            )),
            Arguments.of(new MPScenario(
                "T07: MP Sandbox mas Chave Nula (Disabled)",
                "sandbox", null, "PK-PROD-789",
                true, null
            ))
        );
    }

    record AnalyticsScenario(String description, java.util.List<com.atelie.ecommerce.domain.config.SystemConfig> systemConfigs,
                             boolean ga4Enabled, String ga4MeasurementId,
                             boolean adsEnabled, String adsConversionId) {}

    record MPScenario(String description, String mode, String sandboxKey, String productionKey,
                      boolean expectedDisabled, String expectedKey) {}
}
