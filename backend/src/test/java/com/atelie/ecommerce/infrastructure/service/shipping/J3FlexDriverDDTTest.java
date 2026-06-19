package com.atelie.ecommerce.infrastructure.service.shipping;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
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

import com.atelie.ecommerce.application.service.shipping.J3FlexCepService;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;

/**
 * DDT: J3FlexDriverDDTTest Matriz de dados para validação de driver J3Flex.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DDT: J3FlexDriver - Matriz de Frete J3Flex")
class J3FlexDriverDDTTest {

	@Mock
	private J3FlexCepService cepService;

	@Mock
	private JpaProductRepository productRepository;

	private J3FlexDriver driver;

	@BeforeEach
	void setUp() {
		driver = new J3FlexDriver(cepService, productRepository);
	}

	@ParameterizedTest(name = "{index} => {3}")
	@MethodSource("shippingCalculationCases")
	@DisplayName("DDT: Shipping Calculation and Eligibility")
	void j3Flex_CalculateShipping(String cep, boolean eligible, Map<String, Object> config, String description) {
		when(cepService.isEligible(cep)).thenReturn(eligible);

		Map<String, Object> request = Map.of("cep", cep);
		Map<String, Object> response = driver.execute(request, config);

		assertEquals(eligible, response.get("eligible"), "Eligibility mismatch for " + description);
		if (eligible) {
			BigDecimal expectedCost = new BigDecimal(String.valueOf(config.get("cost")));
			assertEquals(expectedCost, response.get("cost"), "Cost mismatch for " + description);
			String expectedProvider = (String) config.getOrDefault("display_name", "J3 Flex");
			assertEquals(expectedProvider, response.get("provider"), "Provider name mismatch");
		}
	}

	static Stream<Arguments> shippingCalculationCases() {
		return Stream.of(
				Arguments.of("12345678", true, Map.of("cost", "15.00"), "Eligible CEP"),
				Arguments.of("99999999", false, Map.of("cost", "15.00"), "Non-eligible CEP"),
				Arguments.of("12345678", true, Map.of("cost", "20.50", "display_name", "J3 Express"),
						"Custom display name"));
	}
}
