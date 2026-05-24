package com.atelie.ecommerce.application.service.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.test.util.ReflectionTestUtils;

import com.atelie.ecommerce.application.service.config.dto.AnalyticsConfigResponse;
import com.atelie.ecommerce.application.service.config.dto.MercadoPagoConfigResponse;
import com.atelie.ecommerce.domain.config.SystemConfig;
import com.atelie.ecommerce.domain.service.port.ServiceProviderConfigGateway;
import com.fasterxml.jackson.databind.ObjectMapper;

@DisplayName("DDT: PublicConfigService - Fonte da Verdade")
class PublicConfigServiceDDTTest {

	private PublicConfigService service;

	@Mock
	private SystemConfigService systemConfigService;

	@Mock
	private ServiceProviderConfigGateway configGateway;

	private final ObjectMapper objectMapper = new ObjectMapper();

	@BeforeEach
	void setUp() {
		MockitoAnnotations.openMocks(this);
		service = new PublicConfigService(systemConfigService, configGateway, objectMapper);
		ReflectionTestUtils.setField(service, "mode", "production");
		ReflectionTestUtils.setField(service, "sandboxPublicKey", "TEST-SANDBOX-KEY");
		ReflectionTestUtils.setField(service, "productionPublicKey", "APP_USR-PROD-KEY");
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("provideAnalyticsScenarios")
	void getAnalyticsConfig_Scenarios(AnalyticsScenario scenario) {
		when(systemConfigService.getAllCurrentSystemConfigsAsList()).thenReturn(scenario.systemConfigs());

		AnalyticsConfigResponse response = service.getAnalyticsConfig();

		assertEquals(scenario.ga4Enabled(), response.ga4Enabled());
		assertEquals(scenario.ga4MeasurementId(), response.ga4MeasurementId());
		assertEquals(scenario.adsEnabled(), response.adsEnabled());
		assertEquals(scenario.adsConversionId(), response.adsConversionId());
	}

	static Stream<Arguments> provideAnalyticsScenarios() {
		return Stream.of(Arguments.of(new AnalyticsScenario("T01: Analytics Totalmente Habilitado",
				List.of(new SystemConfig("GA4_ENABLED", "true"), new SystemConfig("GA4_MEASUREMENT_ID", "G-123"),
						new SystemConfig("ADS_ENABLED", "true"), new SystemConfig("ADS_CONVERSION_ID", "AW-456")),
				true, "G-123", true, "AW-456")),
				Arguments
						.of(new AnalyticsScenario("T02: Analytics Totalmente Desabilitado (Valores Falsos)",
								List.of(new SystemConfig("GA4_ENABLED", "false"),
										new SystemConfig("ADS_ENABLED", "false")),
								false, null, false, null)),
				Arguments.of(new AnalyticsScenario("T03: Analytics Desabilitado (Configs Vazias)", List.of(), false,
						null, false, null)));
	}

	@DisplayName("T04: mode=production (via .env) com PIX e Card ativos no JSON retorna publicKey de produção")
	@org.junit.jupiter.api.Test
	void getMercadoPagoPublicKey_PixAndCardActiveProduction() {
		// mode = "production" (setado no @BeforeEach via @Value-equivalente)
		String configJson = """
				{
				  "methods": {
				    "enabled": {
				      "pix":  {"active": true,  "discountPercent": 5},
				      "card": {"active": true,  "maxInstallments": 12, "interestFree": 3},
				      "boleto": {"active": false}
				    }
				  }
				}
				""";
		when(configGateway.findConfigJson(eq("MERCADO_PAGO"), eq("PRODUCTION"))).thenReturn(Optional.of(configJson));

		MercadoPagoConfigResponse response = service.getMercadoPagoPublicKey();

		assertFalse(response.disabled());
		assertEquals("APP_USR-PROD-KEY", response.publicKey());
		assertTrue(response.pixActive());
		assertEquals(5.0, response.pixDiscountPercent());
		assertTrue(response.cardActive());
		assertEquals(12, response.maxInstallments());
		assertEquals(3, response.interestFree());
	}

	@DisplayName("T05: mode=sandbox (via .env) devolve publicKey de sandbox")
	@org.junit.jupiter.api.Test
	void getMercadoPagoPublicKey_SandboxMode() {
		ReflectionTestUtils.setField(service, "mode", "sandbox");
		String configJson = """
				{
				  "methods": {
				    "enabled": {
				      "pix":  {"active": true,  "discountPercent": 10},
				      "card": {"active": false}
				    }
				  }
				}
				""";
		when(configGateway.findConfigJson(eq("MERCADO_PAGO"), eq("PRODUCTION"))).thenReturn(Optional.of(configJson));

		MercadoPagoConfigResponse response = service.getMercadoPagoPublicKey();

		assertFalse(response.disabled());
		assertEquals("TEST-SANDBOX-KEY", response.publicKey());
		assertTrue(response.pixActive());
		assertEquals(10.0, response.pixDiscountPercent());
		assertFalse(response.cardActive());
	}

	@DisplayName("T06: Config (flags) ausente no banco devolve disabled=true")
	@org.junit.jupiter.api.Test
	void getMercadoPagoPublicKey_ConfigMissing_Disabled() {
		when(configGateway.findConfigJson(eq("MERCADO_PAGO"), eq("PRODUCTION"))).thenReturn(Optional.empty());

		MercadoPagoConfigResponse response = service.getMercadoPagoPublicKey();

		assertTrue(response.disabled());
		assertNull(response.publicKey());
		assertFalse(response.pixActive());
		assertFalse(response.cardActive());
	}

	@DisplayName("T07: publicKey ausente no .env para o mode atual devolve disabled=true (não consulta DB)")
	@org.junit.jupiter.api.Test
	void getMercadoPagoPublicKey_KeyMissing_Disabled() {
		ReflectionTestUtils.setField(service, "mode", "sandbox");
		ReflectionTestUtils.setField(service, "sandboxPublicKey", "");

		MercadoPagoConfigResponse response = service.getMercadoPagoPublicKey();

		assertTrue(response.disabled());
	}

	@DisplayName("T08: JSON inválido no banco devolve disabled=true sem propagar exceção")
	@org.junit.jupiter.api.Test
	void getMercadoPagoPublicKey_MalformedJson_Disabled() {
		when(configGateway.findConfigJson(eq("MERCADO_PAGO"), eq("PRODUCTION"))).thenReturn(Optional.of("{ not json"));

		MercadoPagoConfigResponse response = service.getMercadoPagoPublicKey();

		assertTrue(response.disabled());
	}

	@DisplayName("T09: methods.enabled ausente no JSON mantém disabled=false porém todos flags false")
	@org.junit.jupiter.api.Test
	void getMercadoPagoPublicKey_NoMethodsNode_AllFlagsFalse() {
		String configJson = "{}";
		when(configGateway.findConfigJson(eq("MERCADO_PAGO"), eq("PRODUCTION"))).thenReturn(Optional.of(configJson));

		MercadoPagoConfigResponse response = service.getMercadoPagoPublicKey();

		assertFalse(response.disabled());
		assertEquals("APP_USR-PROD-KEY", response.publicKey());
		assertFalse(response.pixActive());
		assertFalse(response.cardActive());
		assertEquals(0.0, response.pixDiscountPercent());
	}

	record AnalyticsScenario(String description,
			java.util.List<com.atelie.ecommerce.domain.config.SystemConfig> systemConfigs, boolean ga4Enabled,
			String ga4MeasurementId, boolean adsEnabled, String adsConversionId) {
	}
}
