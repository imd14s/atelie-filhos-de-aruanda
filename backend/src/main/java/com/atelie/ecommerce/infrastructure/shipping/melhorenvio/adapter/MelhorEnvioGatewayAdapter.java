package com.atelie.ecommerce.infrastructure.shipping.melhorenvio.adapter;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.atelie.ecommerce.application.service.shipping.MelhorEnvioAuthService;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.shipping.gateway.ShippingGateway;
import com.atelie.ecommerce.infrastructure.shipping.melhorenvio.MelhorEnvioClient;

/**
 * Adapter for Melhor Envio shipping gateway.
 */
@Component
public class MelhorEnvioGatewayAdapter implements ShippingGateway {

	private static final Logger log = LoggerFactory.getLogger(MelhorEnvioGatewayAdapter.class);

	private final MelhorEnvioClient client;
	private final MelhorEnvioAuthService authService;
	private static final String PROVIDER_NAME = "Melhor Envio";

	public MelhorEnvioGatewayAdapter(MelhorEnvioClient client, MelhorEnvioAuthService authService) {
		this.client = client;
		this.authService = authService;
	}

	@Override
	public Optional<String> addToCart(Order order, Map<String, Object> sellerData) {
		try {
			String token = authService.getValidToken(PROVIDER_NAME);
			String baseUrl = authService.getBaseUrl(PROVIDER_NAME);

			Map<String, Object> cartPayload = prepareCartPayload(order, sellerData);
			Map<String, Object> response = client.addToCart(baseUrl, token, cartPayload);

			return Optional.ofNullable((String) response.get("id"));
		} catch (Exception exception) {
			log.error("Erro ao adicionar pedido {} ao carrinho do Melhor Envio: {}", order.getId(),
					exception.getMessage());
			return Optional.empty();
		}
	}

	@Override
	public boolean checkout(String shippingExternalId) {
		try {
			String token = authService.getValidToken(PROVIDER_NAME);
			String baseUrl = authService.getBaseUrl(PROVIDER_NAME);

			Map<String, Object> checkoutPayload = Map.of("orders", List.of(shippingExternalId));
			client.checkout(baseUrl, token, checkoutPayload);
			return true;
		} catch (Exception exception) {
			log.error("Erro ao realizar checkout da etiqueta {}: {}", shippingExternalId, exception.getMessage());
			return false;
		}
	}

	@Override
	public Optional<String> generateLabelUrl(String shippingExternalId) {
		try {
			String token = authService.getValidToken(PROVIDER_NAME);
			String baseUrl = authService.getBaseUrl(PROVIDER_NAME);

			Map<String, Object> printPayload = Map.of("orders", List.of(shippingExternalId));
			Map<String, Object> response = client.generatePrint(baseUrl, token, printPayload);

			return Optional.ofNullable((String) response.get("url"));
		} catch (Exception exception) {
			log.error("Erro ao gerar URL da etiqueta {}: {}", shippingExternalId, exception.getMessage());
			return Optional.empty();
		}
	}

	@Override
	public boolean generateLabel(String shippingExternalId) {
		try {
			String token = authService.getValidToken(PROVIDER_NAME);
			String baseUrl = authService.getBaseUrl(PROVIDER_NAME);

			Map<String, Object> payload = Map.of("orders", List.of(shippingExternalId));
			client.generate(baseUrl, token, payload);
			log.info("Etiqueta gerada com sucesso para order ID externo: {}", shippingExternalId);
			return true;
		} catch (Exception exception) {
			log.error("Erro ao gerar etiqueta {}: {}", shippingExternalId, exception.getMessage());
			return false;
		}
	}

	@Override
	public Optional<String> fetchTrackingCode(String shippingExternalId) {
		try {
			String token = authService.getValidToken(PROVIDER_NAME);
			String baseUrl = authService.getBaseUrl(PROVIDER_NAME);

			// Primeira tentativa: GET /api/v2/me/orders/{id}
			Map<String, Object> orderInfo = client.getOrderInfo(baseUrl, token, shippingExternalId);
			String tracking = (String) orderInfo.get("tracking");
			if (tracking != null && !tracking.isBlank()) {
				log.info("Tracking code capturado via getOrderInfo para {}: {}", shippingExternalId, tracking);
				return Optional.of(tracking);
			}

			// Fallback: POST /api/v2/me/shipment/tracking
			log.warn("Tracking não encontrado no getOrderInfo para {}. Tentando getTracking...", shippingExternalId);
			Map<String, Object> trackingPayload = Map.of("orders", List.of(shippingExternalId));
			Map<String, Object> trackingResponse = client.getTracking(baseUrl, token, trackingPayload);
			String trackingFallback = (String) trackingResponse.get("tracking");
			if (trackingFallback != null && !trackingFallback.isBlank()) {
				log.info("Tracking code capturado via getTracking para {}: {}", shippingExternalId, trackingFallback);
				return Optional.of(trackingFallback);
			}

			log.warn("Nenhum tracking code disponível para order ID externo: {}", shippingExternalId);
			return Optional.empty();
		} catch (Exception exception) {
			log.error("Erro ao capturar tracking para {}: {}", shippingExternalId, exception.getMessage());
			return Optional.empty();
		}
	}

	private Map<String, Object> prepareCartPayload(Order order, Map<String, Object> seller) {
		Map<String, Object> payload = new HashMap<>();

		String serviceId = order.getShippingServiceId();
		if (serviceId == null || !serviceId.matches("\\d+")) {
			log.error("shippingServiceId inválido para geração de etiqueta: '{}'. O ID deve ser numérico.", serviceId);
			throw new IllegalStateException(
					"shippingServiceId inválido para geração de etiqueta: '" + serviceId + "'. "
							+ "O ID deve ser numérico (ex: 1, 2). Verifique se o pedido tem um serviceId válido.");
		}
		payload.put("service", Integer.parseInt(serviceId));

		// Validar CEP do seller - deve estar configurado no banco
		String sellerCep = (String) seller.get("cep");
		if (sellerCep == null || sellerCep.trim().isEmpty()) {
			throw new IllegalStateException("CEP do vendedor não configurado. Configure MELHOR_ENVIO_SELLER no dashboard.");
		}

		// Remetente (Ateliê/Seller) - dados devem vir configurados do banco
		Map<String, Object> from = new HashMap<>();
		from.put("name", seller.getOrDefault("name", "Ateliê Filhos de Aruanda"));
		from.put("email", seller.getOrDefault("email", "contato@ateliefilhosdearuanda.com.br"));
		from.put("phone", seller.getOrDefault("phone", ""));
		from.put("document", seller.getOrDefault("document", ""));
		from.put("address", seller.getOrDefault("address", ""));
		from.put("number", seller.getOrDefault("number", ""));
		from.put("district", seller.getOrDefault("district", ""));
		from.put("city", seller.getOrDefault("city", ""));
		from.put("state_abbr", seller.getOrDefault("state", ""));
		from.put("postal_code", sellerCep);
		payload.put("from", from);

		// Destinatário (Cliente)
		Map<String, Object> recipient = new HashMap<>();
		recipient.put("name", order.getCustomerName() != null ? order.getCustomerName() : "");
		recipient.put("email", order.getCustomerEmail() != null ? order.getCustomerEmail() : "");
		recipient.put("phone", order.getUserId() != null ? order.getUserId().toString() : "");
		recipient.put("document", order.getCustomerDocument() != null ? order.getCustomerDocument() : "");
		recipient.put("address", order.getShippingStreet() != null ? order.getShippingStreet() : "");
		recipient.put("number", order.getShippingNumber() != null ? order.getShippingNumber() : "");
		recipient.put("district", order.getShippingNeighborhood() != null ? order.getShippingNeighborhood() : "");
		recipient.put("city", order.getShippingCity() != null ? order.getShippingCity() : "");
		recipient.put("state_abbr", order.getShippingState() != null ? order.getShippingState() : "");
		recipient.put("postal_code", order.getShippingZipCode() != null ? order.getShippingZipCode() : "");
		payload.put("to", recipient);

		// Produtos
		List<Map<String, Object>> products = order.getItems().stream().map(item -> {
			Map<String, Object> productData = new HashMap<>();
			productData.put("name", item.getProductName());
			productData.put("quantity", item.getQuantity());
			productData.put("unitary_value", item.getPrice());
			return productData;
		}).collect(Collectors.toList());
		payload.put("products", products);

		// Volumes (Simplificado para o adapter inicial)
		payload.put("volumes", List.of(Map.of("weight", 1, "width", 15, "height", 15, "length", 15)));

		return payload;
	}
}
