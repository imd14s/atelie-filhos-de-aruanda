package com.atelie.ecommerce.application.service.config;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.lenient;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.domain.service.model.ServiceProviderConfig;
import com.atelie.ecommerce.domain.service.port.ServiceProviderConfigGateway;

@ExtendWith(MockitoExtension.class)
@DisplayName("[DDT] ServiceProviderConfigService - Data-Driven Tests")
class ServiceProviderConfigServiceDDTTest {

	@Mock
	private ServiceProviderConfigGateway gateway;

	@InjectMocks
	private ServiceProviderConfigService serviceProviderConfigService;

	@BeforeEach
	void setUp() {
	}

	@Test
	@DisplayName("[CF] List all configs should return all provider configs")
	void listAll_ShouldReturnAll() {
		ServiceProviderConfig config1 = ServiceProviderConfig.builder().id(UUID.randomUUID())
				.providerId(UUID.randomUUID()).environment("PROD").providerCode("MERCADOPAGO").build();

		ServiceProviderConfig config2 = ServiceProviderConfig.builder().id(UUID.randomUUID())
				.providerId(UUID.randomUUID()).environment("DEV").providerCode("STRIPE").build();

		when(gateway.findAll()).thenReturn(List.of(config1, config2));

		List<ServiceProviderConfig> result = serviceProviderConfigService.listAll();

		assertEquals(2, result.size());
		verify(gateway).findAll();
	}

	@Test
	@DisplayName("[CF] Get config by provider and environment should return config")
	void getConfig_ExistingProviderAndEnv_ShouldReturnConfig() {
		UUID providerId = UUID.randomUUID();
		ServiceProviderConfig config = ServiceProviderConfig.builder().id(UUID.randomUUID()).providerId(providerId)
				.environment("PROD").providerCode("MERCADOPAGO").version(1).build();

		when(gateway.findTopByProviderIdAndEnvironmentOrderByVersionDesc(providerId, "PROD"))
				.thenReturn(Optional.of(config));

		Optional<ServiceProviderConfig> result = serviceProviderConfigService.getConfig(providerId, "PROD");

		assertTrue(result.isPresent());
		assertEquals("PROD", result.get().getEnvironment());
	}

	@Test
	@DisplayName("[CF] Get config by non-existing provider should return empty")
	void getConfig_NonExistingProvider_ShouldReturnEmpty() {
		UUID providerId = UUID.randomUUID();

		when(gateway.findTopByProviderIdAndEnvironmentOrderByVersionDesc(providerId, "PROD"))
				.thenReturn(Optional.empty());

		Optional<ServiceProviderConfig> result = serviceProviderConfigService.getConfig(providerId, "PROD");

		assertTrue(result.isEmpty());
	}

	@Test
	@DisplayName("[CF] Upsert new config should create new config with version 1")
	void upsert_NewConfig_ShouldCreateWithVersion1() {
		UUID providerId = UUID.randomUUID();

		when(gateway.findTopByProviderIdAndEnvironmentOrderByVersionDesc(providerId, "PROD"))
				.thenReturn(Optional.empty());
		when(gateway.save(any(ServiceProviderConfig.class))).thenAnswer(invocation -> {
			ServiceProviderConfig config = invocation.getArgument(0);
			config.setId(UUID.randomUUID());
			return config;
		});
		doNothing().when(gateway).refresh();

		ServiceProviderConfig result = serviceProviderConfigService.upsert(providerId, "PROD", "MERCADOPAGO",
				"{\"apiKey\": \"test\"}");

		assertNotNull(result);
		assertEquals(1, result.getVersion());
		assertTrue(result.isActive());
		verify(gateway).save(any(ServiceProviderConfig.class));
	}

	@Test
	@DisplayName("[CF] Upsert existing config should increment version")
	void upsert_ExistingConfig_ShouldIncrementVersion() {
		UUID providerId = UUID.randomUUID();

		ServiceProviderConfig existingConfig = ServiceProviderConfig.builder().id(UUID.randomUUID())
				.providerId(providerId).environment("PROD").version(2).build();

		when(gateway.findTopByProviderIdAndEnvironmentOrderByVersionDesc(providerId, "PROD"))
				.thenReturn(Optional.of(existingConfig));
		when(gateway.save(any(ServiceProviderConfig.class))).thenAnswer(invocation -> {
			ServiceProviderConfig config = invocation.getArgument(0);
			return config;
		});
		doNothing().when(gateway).refresh();

		ServiceProviderConfig result = serviceProviderConfigService.upsert(providerId, "PROD", "MERCADOPAGO",
				"{\"apiKey\": \"new-test\"}");

		assertEquals(3, result.getVersion());
	}

  @Test
  @DisplayName("[BC] Empty list should return empty")
  void listAll_EmptyList_ShouldReturnEmpty() {
    when(gateway.findAll()).thenReturn(List.of());

    List<ServiceProviderConfig> result = serviceProviderConfigService.listAll();

    assertTrue(result.isEmpty());
  }

  record WebhookUrlUpsertScenario(
    String scenarioId,
    String description,
    String securityLevel,
    String configJson,
    boolean shouldThrow,
    String expectedReasonContains
  ) {}

  static Stream<WebhookUrlUpsertScenario> provideWebhookUrlUpsertScenarios() {
    return Stream.of(
      new WebhookUrlUpsertScenario("T01",
        "Config JSON com webhook URL HTTPS pública válida",
        "LOW",
        "{\"webhooks\":{\"url\":\"https://api.minhaloja.com/api/webhooks/mercadopago\"}}",
        false, null),

      new WebhookUrlUpsertScenario("SEC01",
        "Config JSON com webhook URL http (não HTTPS)",
        "HIGH",
        "{\"webhooks\":{\"url\":\"http://api.minhaloja.com/webhook\"}}",
        true, "HTTPS"),

      new WebhookUrlUpsertScenario("SEC02",
        "Config JSON com webhook URL localhost",
        "HIGH",
        "{\"webhooks\":{\"url\":\"https://localhost/webhook\"}}",
        true, "localhost"),

      new WebhookUrlUpsertScenario("SEC03",
        "Config JSON com webhook URL IP privado 192.168.x.x",
        "HIGH",
        "{\"webhooks\":{\"url\":\"https://192.168.1.1/webhook\"}}",
        true, "IP privado"),

      new WebhookUrlUpsertScenario("SEC04",
        "Config JSON com webhook URL IP metadata AWS 169.254.169.254",
        "CRITICAL",
        "{\"webhooks\":{\"url\":\"https://169.254.169.254/latest/meta-data/\"}}",
        true, "IP privado"),

      new WebhookUrlUpsertScenario("SEC05",
        "Config JSON com webhook URL IP loopback 127.0.0.1",
        "HIGH",
        "{\"webhooks\":{\"url\":\"https://127.0.0.1/webhook\"}}",
        true, "IP privado"),

      new WebhookUrlUpsertScenario("BV01",
        "Config JSON sem webhooks (sem validação)",
        "LOW",
        "{\"apiKey\":\"test\"}",
        false, null),

      new WebhookUrlUpsertScenario("BV02",
        "Config JSON com webhooks sem url (sem validação)",
        "LOW",
        "{\"webhooks\":{\"resourceUri\":\"/api/mp\"}}",
        false, null),

      new WebhookUrlUpsertScenario("BV03",
        "Config JSON null (sem validação)",
        "MEDIUM",
        null,
        false, null)
    );
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("provideWebhookUrlUpsertScenarios")
  @DisplayName("[WEBHOOK-URL] upsert validates notification_url in configJson")
  void upsert_WebhookUrlValidation(WebhookUrlUpsertScenario scenario) {
    UUID providerId = UUID.randomUUID();

    lenient().when(gateway.findTopByProviderIdAndEnvironmentOrderByVersionDesc(providerId, "PROD"))
      .thenReturn(Optional.empty());

    if (!scenario.shouldThrow()) {
      when(gateway.save(any(ServiceProviderConfig.class))).thenAnswer(invocation -> {
        ServiceProviderConfig config = invocation.getArgument(0);
        config.setId(UUID.randomUUID());
        return config;
      });
      doNothing().when(gateway).refresh();
    }

    if (scenario.shouldThrow()) {
      IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
        () -> serviceProviderConfigService.upsert(providerId, "PROD", "MERCADOPAGO", scenario.configJson()));
      assertTrue(exception.getMessage().contains(scenario.expectedReasonContains()),
        "Exception message must contain '" + scenario.expectedReasonContains()
        + "' but was: " + exception.getMessage());
    } else {
      ServiceProviderConfig result = serviceProviderConfigService.upsert(
        providerId, "PROD", "MERCADOPAGO", scenario.configJson());
      assertNotNull(result);
    }
  }
}
