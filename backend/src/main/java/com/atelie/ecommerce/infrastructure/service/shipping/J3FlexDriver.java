package com.atelie.ecommerce.infrastructure.service.shipping;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.atelie.ecommerce.application.service.shipping.J3FlexCepService;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.serviceengine.ServiceDriver;
import com.atelie.ecommerce.infrastructure.serviceengine.util.DriverConfigReader;

@Component
public class J3FlexDriver implements ServiceDriver {

	private static final Logger log = LoggerFactory.getLogger(J3FlexDriver.class);

	private final J3FlexCepService cepService;
	private final JpaProductRepository productRepository;

	private static final BigDecimal MAX_HEIGHT_CM = new BigDecimal("100");
	private static final BigDecimal MAX_WEIGHT_KG = new BigDecimal("15");

	// Limites padrao (caixa regular, dimensoes ja incluem +3cm de padding)
	private static final int BOX_MAX_WIDTH_CM = 42;
	private static final int BOX_MAX_HEIGHT_CM = 32;
	private static final int BOX_MAX_LENGTH_CM = 42;

	// Limite estendido para itens altos e estreitos (ex: 10x100x10 +3cm padding = 13x103x13)
	private static final int BOX_EXTENDED_MAX_WIDTH_CM = 13;
	private static final int BOX_EXTENDED_MAX_HEIGHT_CM = 103;
	private static final int BOX_EXTENDED_MAX_LENGTH_CM = 13;

	public J3FlexDriver(J3FlexCepService cepService, JpaProductRepository productRepository) {
		this.cepService = cepService;
		this.productRepository = productRepository;
	}

	@Override
	public String driverKey() {
		return "shipping.j3flex";
	}

	@Override
	public ServiceType serviceType() {
		return ServiceType.SHIPPING;
	}

	@Override
	public Map<String, Object> execute(Map<String, Object> request, Map<String, Object> config) {
		String postalCode = (String) request.getOrDefault("cep", "");
		boolean eligible = cepService.isEligible(postalCode);

		if (!eligible) {
			return ineligibleResponse();
		}

		if (!isWithinLimits(request)) {
			return ineligibleResponse();
		}

		BigDecimal cost = DriverConfigReader.requireBigDecimal(config, "cost");
		String deliveryDaysStr = DriverConfigReader.optionalString(config, "delivery_days", "3");
		int deliveryDays = Integer.parseInt(deliveryDaysStr);
		String providerName = DriverConfigReader.optionalString(config, "display_name", "J3 Flex");

		BigDecimal freeShippingMin = parseAmount(DriverConfigReader.optionalString(config, "free_shipping_min", "0"));
		BigDecimal subtotal = parseAmount(String.valueOf(request.getOrDefault("subtotal", "0")));
		boolean freeShipping = freeShippingMin.signum() > 0 && subtotal.compareTo(freeShippingMin) >= 0;

		Map<String, Object> response = new HashMap<>();
		response.put("provider", providerName);
		response.put("cost", freeShipping ? BigDecimal.ZERO : cost);
		response.put("eligible", true);
		response.put("delivery_time", deliveryDays);
		response.put("free_shipping", freeShipping);
		response.put("free_shipping_min", freeShippingMin);

		return response;
	}

	/**
	 * Builds and returns an ineligible response map.
	 *
	 * @return map with eligible=false and provider name
	 */
	private Map<String, Object> ineligibleResponse() {
		Map<String, Object> response = new HashMap<>();
		response.put("eligible", false);
		response.put("provider", "J3 Flex");
		return response;
	}

	/**
	 * Validates whether the request items fit within J3Flex delivery limits:
	 * <ul>
	 *   <li>Total weight &le; 15kg</li>
	 *   <li>Package dimensions fit either standard (42x32x42) or extended (13x103x13) limits</li>
	 *   <li>All products must have complete dimension data (no nulls allowed)</li>
	 * </ul>
	 * Dimensions are calculated by {@link BoxDimensionCalculator} which already
	 * includes +3cm padding; both limit sets already account for this padding.
	 *
	 * @param request the shipping request map with "items"
	 * @return true if all items pass limits, false otherwise
	 */
	private boolean isWithinLimits(Map<String, Object> request) {
		List<Map<String, Object>> items = (List<Map<String, Object>>) request.getOrDefault("items",
				java.util.Collections.emptyList());

		if (items.isEmpty())
			return true;

		BigDecimal totalWeightKg = BigDecimal.ZERO;
		List<Map<String, Object>> productsForBox = new ArrayList<>();

for (Object itemObj : items) {
			UUID productId = null;
			int quantity = 1;

			if (itemObj instanceof Map) {
				Map itemMap = (Map) itemObj;
				Object productIdObj = itemMap.get("productId");
				productId = (productIdObj instanceof UUID)
						? (UUID) productIdObj
						: UUID.fromString(productIdObj.toString());
				Object quantityValue = itemMap.get("quantity");
				quantity = (quantityValue instanceof Number) ? ((Number) quantityValue).intValue() : 1;
			} else {
				try {
					productId = (UUID) itemObj.getClass().getMethod("getProductId").invoke(itemObj);
					Object quantityObj = itemObj.getClass().getMethod("getQuantity").invoke(itemObj);
					quantity = (quantityObj instanceof Number carrierName) ? carrierName.intValue() : 1;
				} catch (Exception reflectionException) {
					// reflection falhou, productId permanece null
				}
			}

			if (productId == null)
				continue;

			ProductEntity product = productRepository.findById(productId).orElse(null);
			if (product == null)
				continue;

			// Rejeita se faltar qualquer dimensao obrigatoria
			BigDecimal height = product.getHeight();
			BigDecimal width = product.getWidth();
			BigDecimal length = product.getLength();
			if (width == null || height == null || length == null) {
				log.warn("[J3Flex] Produto '{}' possui dimensoes incompletas (w={}, h={}, l={}), rejeitando",
						product.getTitle(), width, height, length);
				return false;
			}

			// Altura individual > 100cm -> rejeita
			if (height.compareTo(MAX_HEIGHT_CM) > 0) {
				log.info("[J3Flex] Produto '{}' altura {}cm excede limite de {}cm para entrega por moto",
						product.getTitle(), height, MAX_HEIGHT_CM);
				return false;
			}

			// Acumula peso
			BigDecimal weightGrams = product.getWeight();
			if (weightGrams != null) {
				BigDecimal weightKg = weightGrams.divide(new BigDecimal("1000.0"), 3, BigDecimal.ROUND_HALF_UP);
				totalWeightKg = totalWeightKg.add(weightKg.multiply(new BigDecimal(quantity)));
			}

			// Coleta dimensoes para calculo da caixa
			Map<String, Object> productEntry = new HashMap<>();
			productEntry.put("width", width.setScale(0, BigDecimal.ROUND_HALF_UP).intValue());
			productEntry.put("height", height.setScale(0, BigDecimal.ROUND_HALF_UP).intValue());
			productEntry.put("length", length.setScale(0, BigDecimal.ROUND_HALF_UP).intValue());
			productEntry.put("quantity", quantity);
			productsForBox.add(productEntry);
		}

		// Verifica peso total
		if (totalWeightKg.compareTo(MAX_WEIGHT_KG) > 0) {
			log.info("[J3Flex] Peso total {}kg excede limite de {}kg para entrega por moto",
					totalWeightKg.setScale(1, BigDecimal.ROUND_HALF_UP), MAX_WEIGHT_KG);
			return false;
		}

		// Verifica dimensoes da caixa
		if (!productsForBox.isEmpty()) {
			int[] boxDims = BoxDimensionCalculator.estimateMixedBoxDimensions(productsForBox);
			int boxW = boxDims[0];
			int boxH = boxDims[1];
			int boxL = boxDims[2];

			// Limite padrao: 42x32x42
			if (boxW <= BOX_MAX_WIDTH_CM && boxH <= BOX_MAX_HEIGHT_CM && boxL <= BOX_MAX_LENGTH_CM) {
				return true;
			}

			// Limite estendido: 13x103x13 (para itens altos e estreitos, ja com +3cm padding)
			if (boxW <= BOX_EXTENDED_MAX_WIDTH_CM
					&& boxH <= BOX_EXTENDED_MAX_HEIGHT_CM
					&& boxL <= BOX_EXTENDED_MAX_LENGTH_CM) {
				return true;
			}

			log.info("[J3Flex] Dimensoes do volume {}x{}x{}cm excedem limites (padrao 42x32x42 ou estendido 13x103x13)",
					boxW, boxH, boxL);
			return false;
		}

		return true;
	}

	/**
	 * Converts a text value to BigDecimal. Returns zero when the value is null,
	 * empty, or unparseable.
	 *
	 * @param rawValue raw value from config or request
	 * @return BigDecimal value, or BigDecimal.ZERO when unparseable
	 */
	private BigDecimal parseAmount(String rawValue) {
		if (rawValue == null || rawValue.isBlank()) {
			return BigDecimal.ZERO;
		}
		try {
			return new BigDecimal(rawValue.trim());
		} catch (NumberFormatException exception) {
			return BigDecimal.ZERO;
		}
	}
}
