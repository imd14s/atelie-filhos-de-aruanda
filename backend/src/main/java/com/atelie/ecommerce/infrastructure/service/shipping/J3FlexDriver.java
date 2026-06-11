package com.atelie.ecommerce.infrastructure.service.shipping;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.application.service.shipping.J3FlexCepService;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import com.atelie.ecommerce.infrastructure.serviceengine.ServiceDriver;
import com.atelie.ecommerce.infrastructure.serviceengine.util.DriverConfigReader;

@Component
public class J3FlexDriver implements ServiceDriver {

	private final J3FlexCepService cepService;

	public J3FlexDriver(J3FlexCepService cepService) {
		this.cepService = cepService;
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
			Map<String, Object> response = new HashMap<>();
			response.put("eligible", false);
			response.put("provider", "J3 Flex");
			return response;
		}

		BigDecimal cost = DriverConfigReader.requireBigDecimal(config, "cost");
		// Previsão de entrega em dias úteis
		String deliveryDaysStr = DriverConfigReader.optionalString(config, "delivery_days", "3");
		int deliveryDays = Integer.parseInt(deliveryDaysStr);
		String providerName = DriverConfigReader.optionalString(config, "display_name", "J3 Flex");

		// Frete grátis quando a compra atinge o valor mínimo configurado
		// (free_shipping_min). Valor 0/ausente desativa a regra.
		BigDecimal freeShippingMin = parseAmount(DriverConfigReader.optionalString(config, "free_shipping_min", "0"));
		BigDecimal subtotal = parseAmount(String.valueOf(request.getOrDefault("subtotal", "0")));
		boolean freeShipping = freeShippingMin.signum() > 0 && subtotal.compareTo(freeShippingMin) >= 0;

		Map<String, Object> response = new HashMap<>();
		response.put("provider", providerName);
		response.put("cost", freeShipping ? BigDecimal.ZERO : cost);
		response.put("eligible", true);
		response.put("delivery_time", deliveryDays); // Consistência com outros drivers
		response.put("free_shipping", freeShipping);
		// Limite para frete grátis (0/ausente = regra desativada). O ShippingService
		// propaga este valor como freeShippingThreshold para a barra de progresso do front.
		response.put("free_shipping_min", freeShippingMin);

		return response;
	}

	/**
	 * Converte um valor textual em BigDecimal de forma tolerante. Retorna zero
	 * quando o valor é nulo, vazio ou inválido (ex.: config de frete grátis não
	 * preenchida).
	 *
	 * @param rawValue valor bruto vindo do config ou do request.
	 * @return o valor como BigDecimal, ou BigDecimal.ZERO quando não parseável.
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
