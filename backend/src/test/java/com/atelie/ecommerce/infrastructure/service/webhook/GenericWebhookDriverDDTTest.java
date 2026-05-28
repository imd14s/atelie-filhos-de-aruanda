package com.atelie.ecommerce.infrastructure.service.webhook;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestTemplate;

import com.atelie.ecommerce.domain.service.model.ServiceType;

/**
 * DDT: GenericWebhookDriverDDTTest Matriz de dados para validação de driver de webhook genérico.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DDT: GenericWebhookDriver - Matriz de Webhook")
class GenericWebhookDriverDDTTest {

	@Mock
	private RestTemplate restTemplate;

	private GenericWebhookDriver driver;

	/** Concrete implementation for testing abstract class. */
	static class TestWebhookDriver extends GenericWebhookDriver {
		public TestWebhookDriver(RestTemplate restTemplate) {
			super(restTemplate);
		}

		@Override
		public String driverKey() {
			return "test.webhook";
		}

		@Override
		public ServiceType serviceType() {
			return ServiceType.GENERIC;
		}
	}

	@BeforeEach
	void setUp() {
		driver = new TestWebhookDriver(restTemplate);
	}

	@ParameterizedTest(name = "[{index}] {2}")
	@MethodSource("webhookProcessingCases")
	@DisplayName("DDT: Webhook Processing and Mapping")
	void webhookDriver_Process(Map<String, Object> payload, Map<String, Object> mockResponse, String description) {
		Map<String, Object> config = Map.of("resourceUri", "http://test.com", "auth_token", "secret");

		when(restTemplate.postForObject(eq("http://test.com"), any(), eq(Map.class)))
				.thenReturn(mockResponse);

		Map<String, Object> result = driver.execute(payload, config);

		assertNotNull(result);
		assertEquals("WEBHOOK_GENERIC", result.get("provider"));
		if (mockResponse != null) {
			if (mockResponse.containsKey("status")) {
				assertEquals(mockResponse.get("status"), result.get("status"));
			}
			if (mockResponse.containsKey("cost")) {
				assertEquals(mockResponse.get("cost"), result.get("cost"));
			}
		}
	}

	static Stream<Arguments> webhookProcessingCases() {
		return Stream.of(
				Arguments.of(Map.of("id", "123"), Map.of("status", "ok"), "[CF] Success with status"),
				Arguments.of(Map.of("id", "456"), Map.of("cost", 10.5), "[CF] Success with cost mapping"),
				Arguments.of(Map.of(), null, "[BC] Empty response from external service"));
	}

	@Test
	@DisplayName("DDT: Webhook Validation - Missing URL")
	void webhookDriver_Validation_MissingUrl() {
		Map<String, Object> emptyConfig = Map.of();
		assertThrows(IllegalArgumentException.class, () -> driver.execute(Map.of(), emptyConfig),
				"Should throw IllegalArgumentException if resourceUri is missing");
	}

	/** Teste de invariante: Exceção na chamada deve ser capturada. */
	@Test
	@DisplayName("DDT: Invariant - RestTemplate Exception Captured")
	void invariant_RestTemplateExceptionCaptured() {
		Map<String, Object> config = Map.of("resourceUri", "http://test.com");
		when(restTemplate.postForObject(anyString(), any(), any()))
				.thenThrow(new RuntimeException("Connection Failed"));

		Map<String, Object> result = driver.execute(Map.of(), config);

		assertTrue((Boolean) result.get("error"));
		assertEquals("Connection Failed", result.get("message"));
	}
}
