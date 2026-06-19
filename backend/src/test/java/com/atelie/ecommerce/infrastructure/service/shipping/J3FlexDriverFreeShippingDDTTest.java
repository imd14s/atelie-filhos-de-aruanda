package com.atelie.ecommerce.infrastructure.service.shipping;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.atelie.ecommerce.application.service.shipping.J3FlexCepService;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

/**
 * DDT: valida a regra de frete grátis do J3Flex por valor mínimo de compra
 * (config {@code free_shipping_min} vs {@code subtotal} do request).
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("DDT: J3FlexDriver - Frete Grátis por Valor Mínimo")
class J3FlexDriverFreeShippingDDTTest {

	private static final String ELIGIBLE_CEP = "12345678";
	private static final UUID PRODUCT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

	@Mock
	private J3FlexCepService cepService;

	@Mock
	private JpaProductRepository productRepository;

	private J3FlexDriver driver;

	@BeforeEach
	void setUp() {
		driver = new J3FlexDriver(cepService, productRepository);

		ProductEntity product = mock(ProductEntity.class);
		when(product.getHeight()).thenReturn(new BigDecimal("10.0"));
		when(product.getWidth()).thenReturn(new BigDecimal("10.0"));
		when(product.getLength()).thenReturn(new BigDecimal("10.0"));
		when(product.getWeight()).thenReturn(new BigDecimal("500.0"));
		when(product.getTitle()).thenReturn("Produto Teste");
		lenient().when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
	}

	@ParameterizedTest(name = "{index} => {4}")
	@MethodSource("freeShippingCases")
	@DisplayName("DDT: Liberação de frete grátis por valor mínimo")
	void j3Flex_FreeShippingByMinimum(String freeShippingMin, String subtotal, boolean expectedFree,
			String expectedCost, String description) {
		when(cepService.isEligible(ELIGIBLE_CEP)).thenReturn(true);

		Map<String, Object> config = new HashMap<>();
		config.put("cost", "15.00");
		config.put("free_shipping_min", freeShippingMin);

		Map<String, Object> request = new HashMap<>();
		request.put("cep", ELIGIBLE_CEP);
		request.put("subtotal", new BigDecimal(subtotal));
		request.put("items", List.of(Map.of("productId", PRODUCT_ID, "quantity", 1)));

		Map<String, Object> response = driver.execute(request, config);

		assertEquals(expectedFree, response.get("free_shipping"), "free_shipping mismatch: " + description);
		assertEquals(new BigDecimal(expectedCost), response.get("cost"), "cost mismatch: " + description);
	}

	static Stream<Arguments> freeShippingCases() {
		return Stream.of(
				Arguments.of("100", "100.00", true, "0", "Subtotal igual ao limite → grátis"),
				Arguments.of("100", "250.00", true, "0", "Subtotal acima do limite → grátis"),
				Arguments.of("200", "150.00", false, "15.00", "Subtotal abaixo do limite → cobra"),
				Arguments.of("0", "999.00", false, "15.00", "Limite 0 (desativado) → nunca grátis"));
	}

	@org.junit.jupiter.api.Test
	@DisplayName("Sem free_shipping_min e sem subtotal → cobra normalmente")
	void j3Flex_NoFreeShippingConfig_chargesCost() {
		when(cepService.isEligible(ELIGIBLE_CEP)).thenReturn(true);

		Map<String, Object> config = new HashMap<>();
		config.put("cost", "15.00");

		Map<String, Object> request = new HashMap<>();
		request.put("cep", ELIGIBLE_CEP);

		Map<String, Object> response = driver.execute(request, config);

		assertEquals(false, response.get("free_shipping"));
		assertEquals(new BigDecimal("15.00"), response.get("cost"));
	}
}
