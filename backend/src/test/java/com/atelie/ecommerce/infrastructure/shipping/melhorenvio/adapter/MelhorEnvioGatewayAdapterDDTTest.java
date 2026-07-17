package com.atelie.ecommerce.infrastructure.shipping.melhorenvio.adapter;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.application.service.shipping.MelhorEnvioAuthService;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.shipping.melhorenvio.MelhorEnvioClient;

/**
 * Testes DDT para MelhorEnvioGatewayAdapter — métodos generateLabel e
 * fetchTrackingCode.
 */
@ExtendWith(MockitoExtension.class)
class MelhorEnvioGatewayAdapterDDTTest {

    @Mock
    private MelhorEnvioClient client;

    @Mock
    private MelhorEnvioAuthService authService;

    @Mock
    private JpaProductRepository productRepository;

    private MelhorEnvioGatewayAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new MelhorEnvioGatewayAdapter(client, authService, productRepository);
        lenient().when(authService.getValidToken(anyString())).thenReturn("valid-token");
        lenient().when(authService.getBaseUrl(anyString())).thenReturn("https://sandbox.melhorenvio.com");
    }

    record GenerateLabelScenario(String description, boolean clientSuccess, boolean expectedResult) {
    }

    static Stream<GenerateLabelScenario> provideGenerateLabelScenarios() {
        return Stream.of(
                new GenerateLabelScenario("T01: generateLabel com sucesso", true, true),
                new GenerateLabelScenario("T02: generateLabel com exception do client", false, false));
    }

	@ParameterizedTest(name = "{0}")
	@MethodSource("provideGenerateLabelScenarios")
	@DisplayName("generateLabel — cenários")
	void generateLabel_Scenarios(GenerateLabelScenario scenario) {
		String externalId = "order_123";

		if (scenario.clientSuccess()) {
			when(client.generate(anyString(), anyString(), anyMap()))
					.thenReturn(Map.of("status", "generated"));
		} else {
			when(client.generate(anyString(), anyString(), anyMap()))
					.thenThrow(new RuntimeException("API error"));
		}

		boolean result = adapter.generateLabel(externalId);

		assertEquals(scenario.expectedResult(), result);
		verify(client).generate(anyString(), anyString(), argThat(payload -> {
			Map<?, ?> map = (Map<?, ?>) payload;
			return List.of("order_123").equals(map.get("orders"));
		}));
	}

    record FetchTrackingScenario(String description, boolean orderInfoHasTracking, boolean trackingEndpointHasTracking,
            boolean expectedPresent, String expectedCode) {
    }

    static Stream<FetchTrackingScenario> provideFetchTrackingScenarios() {
        return Stream.of(
                new FetchTrackingScenario("T03: tracking no getOrderInfo", true, false, true, "AB123456789BR"),
                new FetchTrackingScenario("T04: tracking vazio no getOrderInfo, fallback no getTracking", false, true,
                        true, "CD987654321BR"),
                new FetchTrackingScenario("T05: sem tracking em ambos endpoints", false, false, false, null));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("provideFetchTrackingScenarios")
    @DisplayName("fetchTrackingCode — cenários")
    void fetchTrackingCode_Scenarios(FetchTrackingScenario scenario) {
        String externalId = "order_123";

        Map<String, Object> orderInfoResponse = scenario.orderInfoHasTracking()
                ? Map.of("tracking", scenario.expectedCode(), "status", "released")
                : Map.of("status", "released");

        when(client.getOrderInfo(anyString(), anyString(), eq(externalId)))
                .thenReturn(orderInfoResponse);

		if (!scenario.orderInfoHasTracking() && scenario.trackingEndpointHasTracking()) {
			Map<String, Object> trackingResponse = Map.of("tracking", scenario.expectedCode());
			when(client.getTracking(anyString(), anyString(), anyMap()))
					.thenReturn(trackingResponse);
		}

		Optional<String> result = adapter.fetchTrackingCode(externalId);

		assertEquals(scenario.expectedPresent(), result.isPresent());
		if (scenario.expectedPresent()) {
			assertEquals(scenario.expectedCode(), result.get());
		}
		verify(client).getOrderInfo(anyString(), anyString(), eq(externalId));

		if (scenario.orderInfoHasTracking()) {
			verify(client, never()).getTracking(anyString(), anyString(), anyMap());
		} else {
			verify(client).getTracking(anyString(), anyString(), argThat(payload -> {
				Map<?, ?> map = (Map<?, ?>) payload;
				return List.of("order_123").equals(map.get("orders"));
			}));
		}
	}

	// ========================================================================
	// generateLabelUrl
	// ========================================================================

	record GenerateLabelUrlScenario(String description, boolean clientSuccess, String urlResponse,
			boolean expectedPresent) {
	}

	static Stream<GenerateLabelUrlScenario> provideGenerateLabelUrlScenarios() {
		return Stream.of(
				new GenerateLabelUrlScenario("T07: generateLabelUrl com sucesso", true, "https://melhorenvio.com/label/123",
						true),
				new GenerateLabelUrlScenario("T08: generateLabelUrl sem url na resposta", true, null, false),
				new GenerateLabelUrlScenario("T09: generateLabelUrl com exception do client", false, null, false));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("provideGenerateLabelUrlScenarios")
	@DisplayName("generateLabelUrl — cenários")
	void generateLabelUrl_Scenarios(GenerateLabelUrlScenario scenario) {
		String externalId = "order_123";

		if (scenario.clientSuccess()) {
			Map<String, Object> printResponse = new java.util.HashMap<>();
			if (scenario.urlResponse() != null) {
				printResponse.put("url", scenario.urlResponse());
			}
			when(client.generatePrint(anyString(), anyString(), anyMap()))
					.thenReturn(printResponse);
		} else {
			when(client.generatePrint(anyString(), anyString(), anyMap()))
					.thenThrow(new RuntimeException("API error"));
		}

		Optional<String> result = adapter.generateLabelUrl(externalId);

		assertEquals(scenario.expectedPresent(), result.isPresent());
		if (scenario.expectedPresent()) {
			assertEquals(scenario.urlResponse(), result.get());
		}
		verify(client).generatePrint(anyString(), anyString(), argThat(payload -> {
			Map<?, ?> map = (Map<?, ?>) payload;
			return "public".equals(map.get("mode")) && List.of("order_123").equals(map.get("orders"));
		}));
	}

	// ========================================================================
	// checkout
	// ========================================================================

	record CheckoutScenario(String description, boolean clientSuccess, boolean expectedResult) {
	}

	static Stream<CheckoutScenario> provideCheckoutScenarios() {
		return Stream.of(
				new CheckoutScenario("T10: checkout com sucesso", true, true),
				new CheckoutScenario("T11: checkout com exception do client", false, false));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("provideCheckoutScenarios")
	@DisplayName("checkout — cenários")
	void checkout_Scenarios(CheckoutScenario scenario) {
		String externalId = "order_123";

		if (scenario.clientSuccess()) {
			when(client.checkout(anyString(), anyString(), anyMap()))
					.thenReturn(Map.of("status", "success"));
		} else {
			when(client.checkout(anyString(), anyString(), anyMap()))
					.thenThrow(new RuntimeException("API error"));
		}

		boolean result = adapter.checkout(externalId);

		assertEquals(scenario.expectedResult(), result);
		verify(client).checkout(anyString(), anyString(), argThat(payload -> {
			Map<?, ?> map = (Map<?, ?>) payload;
			return List.of("order_123").equals(map.get("orders"));
		}));
	}

	@org.junit.jupiter.api.Test
	@DisplayName("T06: fetchTrackingCode com exception no getOrderInfo")
	void fetchTrackingCode_Exception() {
        when(client.getOrderInfo(anyString(), anyString(), anyString()))
                .thenThrow(new RuntimeException("Network error"));

        Optional<String> result = adapter.fetchTrackingCode("order_123");

        assertFalse(result.isPresent());
    }
}
