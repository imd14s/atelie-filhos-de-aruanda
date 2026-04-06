package com.atelie.ecommerce.application.service.config;

import com.atelie.ecommerce.application.service.config.dto.AnalyticsConfigResponse;
import com.atelie.ecommerce.application.service.config.dto.MercadoPagoConfigResponse;
import com.atelie.ecommerce.domain.config.SystemConfig;
import com.atelie.ecommerce.domain.service.port.ServiceProviderConfigGateway;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@DisplayName("DDT: PublicConfigService - Fonte da Verdade")
class PublicConfigServiceDDTTest {

    private PublicConfigService service;

    @Mock
    private com.atelie.ecommerce.domain.service.port.ServiceProviderConfigGateway configGateway;

    @Mock
    private com.atelie.ecommerce.application.service.config.SystemConfigService systemConfigService;

    @Mock
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        service = new PublicConfigService(configGateway, systemConfigService, objectMapper);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("provideAnalyticsScenarios")
    void getAnalyticsConfig_Scenarios(AnalyticsScenario scenario) {
        // SOLUÇÃO DEFINITIVA: Usar o método renomeado para evitar colisões de tipos genéricos no Mockito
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
    void getMercadoPagoPublicKey_Scenarios(MPScenario scenario) throws Exception {
        when(configGateway.findConfigJson("mercadopago", "production"))
                .thenReturn(Optional.ofNullable(scenario.rawJson()));

        if (scenario.rawJson() != null) {
            when(objectMapper.readTree(scenario.rawJson())).thenReturn(scenario.parsedJson());
        }

        MercadoPagoConfigResponse response = service.getMercadoPagoPublicKey();

        assertEquals(scenario.disabled(), response.disabled());
        assertEquals(scenario.publicKey(), response.publicKey());
    }

    static Stream<Arguments> provideMPScenarios() {
        return Stream.of(
            Arguments.of(new MPScenario(
                "T04: MP Ativo com Chave Válida",
                "{\"public_key\": \"PK-123\", \"disabled\": false}",
                mockJsonNode("PK-123", false),
                false, "PK-123"
            )),
            Arguments.of(new MPScenario(
                "T05: MP Desabilitado Explicitamente",
                "{\"public_key\": \"PK-123\", \"disabled\": true}",
                mockJsonNode("PK-123", true),
                true, "PK-123"
            )),
            Arguments.of(new MPScenario(
                "T06: MP Sem Configuração (Null)",
                null, null, true, null
            ))
        );
    }

    private static JsonNode mockJsonNode(String key, boolean disabled) {
        JsonNode node = mock(JsonNode.class);
        JsonNode keyNode = mock(JsonNode.class);
        JsonNode disabledNode = mock(JsonNode.class);

        when(node.get("public_key")).thenReturn(keyNode);
        when(keyNode.asText()).thenReturn(key);
        
        when(node.has("disabled")).thenReturn(true);
        when(node.get("disabled")).thenReturn(disabledNode);
        when(disabledNode.asBoolean()).thenReturn(disabled);
        
        when(node.has("public_key")).thenReturn(true);
        
        return node;
    }

    record AnalyticsScenario(String description, java.util.List<com.atelie.ecommerce.domain.config.SystemConfig> systemConfigs,
                             boolean ga4Enabled, String ga4MeasurementId,
                             boolean adsEnabled, String adsConversionId) {}

    record MPScenario(String description, String rawJson, JsonNode parsedJson,
                      boolean disabled, String publicKey) {}
}
