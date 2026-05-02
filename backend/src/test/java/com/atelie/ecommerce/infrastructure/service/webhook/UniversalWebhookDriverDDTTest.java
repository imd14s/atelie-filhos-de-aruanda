package com.atelie.ecommerce.infrastructure.service.webhook;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestTemplate;

/**
 * DDT: UniversalWebhookDriverDDTTest Matriz de dados para validação de driver de webhook universal.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DDT: UniversalWebhookDriver - Matriz de Webhook Universal")
class UniversalWebhookDriverDDTTest {

	@Mock
	private RestTemplate restTemplate;

	private UniversalWebhookDriver driver;

	@BeforeEach
	void setUp() {
		driver = new UniversalWebhookDriver(restTemplate);
	}

	@ParameterizedTest(name = "[{index}] {2}")
	@MethodSource("universalWebhookCases")
	@DisplayName("DDT: Universal Webhook Processing")
	void universalWebhook_Process(String provider, Map<String, Object> payload, String description) {
		Map<String, Object> config = Map.of("resourceUri", "http://universal.com/" + provider);

		when(restTemplate.postForObject(eq("http://universal.com/" + provider), any(), eq(Map.class)))
				.thenReturn(Map.of("received", true, "provider_ref", provider));

		Map<String, Object> result = driver.execute(payload, config);

		assertNotNull(result);
		assertEquals("WEBHOOK_GENERIC", result.get("provider"));
		Map<String, Object> raw = (Map<String, Object>) result.get("raw_response");
		assertEquals(true, raw.get("received"));
		assertEquals(provider, raw.get("provider_ref"));
	}

	static Stream<Arguments> universalWebhookCases() {
		return Stream.of(
				Arguments.of("mercadopago", Map.of("type", "payment"), "MercadoPago webhook"),
				Arguments.of("stripe", Map.of("type", "charge"), "Stripe webhook"),
				Arguments.of("paypal", Map.of("type", "order"), "PayPal webhook"));
	}
}
