package com.atelie.ecommerce.infrastructure.shipping.melhorenvio.adapter;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.atelie.ecommerce.application.service.shipping.MelhorEnvioAuthService;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.shipping.gateway.ShippingGateway;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.shipping.melhorenvio.MelhorEnvioClient;

/**
 * Adapter for Melhor Envio shipping gateway.
 */
@Component
public class MelhorEnvioGatewayAdapter implements ShippingGateway {

	private static final Logger log = LoggerFactory.getLogger(MelhorEnvioGatewayAdapter.class);

	private final MelhorEnvioClient client;
	private final MelhorEnvioAuthService authService;
	private final JpaProductRepository productRepository;
	private static final String PROVIDER_NAME = "Melhor Envio";

	public MelhorEnvioGatewayAdapter(MelhorEnvioClient client, MelhorEnvioAuthService authService,
			JpaProductRepository productRepository) {
		this.client = client;
		this.authService = authService;
		this.productRepository = productRepository;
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

			Map<String, Object> printPayload = Map.of("mode", "public", "orders", List.of(shippingExternalId));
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

		// Remetente (Ateliê/Seller) - dados configurados no dashboard
		Map<String, Object> from = new HashMap<>();
		from.put("name", seller.getOrDefault("name", "Ateliê Filhos de Aruanda"));
		from.put("email", seller.getOrDefault("email", "contato@ateliefilhosdearuanda.com.br"));
		from.put("phone", seller.getOrDefault("phone", ""));
		from.put("document", seller.getOrDefault("document", ""));
		String companyDocument = (String) seller.get("company_document");
		if (companyDocument != null && !companyDocument.isBlank()) {
			from.put("company_document", companyDocument);
		}
		String fromStateRegister = (String) seller.getOrDefault("state_register", "ISENTO");
		if (fromStateRegister != null && !fromStateRegister.isBlank()) {
			from.put("state_register", fromStateRegister);
		}
		from.put("address", seller.getOrDefault("address", ""));
		from.put("number", seller.getOrDefault("number", ""));
		from.put("complement", seller.getOrDefault("complement", ""));
		from.put("district", seller.getOrDefault("district", ""));
		from.put("city", seller.getOrDefault("city", ""));
		from.put("state_abbr", seller.getOrDefault("state", ""));
		from.put("postal_code", sellerCep);
		payload.put("from", from);

		// Destinatário (Cliente)
		Map<String, Object> recipient = new HashMap<>();
		recipient.put("name", order.getCustomerName() != null ? order.getCustomerName() : "");
		recipient.put("email", order.getCustomerEmail() != null ? order.getCustomerEmail() : "");
		recipient.put("phone", order.getCustomerPhone() != null ? order.getCustomerPhone() : "");
		recipient.put("document", order.getCustomerDocument() != null ? order.getCustomerDocument() : "");
		String stateRegister = order.getCustomerStateRegister();
		recipient.put("state_register", stateRegister != null && !stateRegister.isBlank() ? stateRegister : "ISENTO");
		recipient.put("country_id", "BR");
		recipient.put("address", order.getShippingStreet() != null ? order.getShippingStreet() : "");
		recipient.put("number", order.getShippingNumber() != null ? order.getShippingNumber() : "");
		recipient.put("complement", order.getShippingComplement() != null ? order.getShippingComplement() : "");
		recipient.put("district", order.getShippingNeighborhood() != null ? order.getShippingNeighborhood() : "");
		recipient.put("city", order.getShippingCity() != null ? order.getShippingCity() : "");
		recipient.put("state_abbr", order.getShippingState() != null ? order.getShippingState() : "");
		recipient.put("postal_code", order.getShippingZipCode() != null ? order.getShippingZipCode() : "");
		payload.put("to", recipient);

		// Produtos
		java.math.BigDecimal insuranceTotal = java.math.BigDecimal.ZERO;
		List<Map<String, Object>> products = order.getItems().stream().map(item -> {
			Map<String, Object> productData = new HashMap<>();
			productData.put("name", item.getProductName());
			productData.put("quantity", item.getQuantity());
			productData.put("unitary_value", item.getPrice());
			return productData;
		}).collect(Collectors.toList());
		for (var item : order.getItems()) {
			if (item.getPrice() != null && item.getQuantity() != null) {
				insuranceTotal = insuranceTotal.add(item.getPrice().multiply(
						java.math.BigDecimal.valueOf(item.getQuantity())));
			}
		}
		payload.put("products", products);

		// Volumes — carregar dimensões reais dos produtos do banco
		double totalWeightGrams = 0;
		double maxHeight = 0;
		double maxWidth = 0;
		double maxLength = 0;
		boolean hasValidProducts = false;

		for (var item : order.getItems()) {
			if (item.getProductId() == null) continue;
			try {
				ProductEntity product = productRepository.findById(UUID.fromString(item.getProductId())).orElse(null);
				if (product == null) continue;

				double quantity = item.getQuantity() != null ? item.getQuantity().doubleValue() : 1;
				totalWeightGrams += quantity * (product.getWeight() != null ? product.getWeight().doubleValue() : 0);
				maxHeight = Math.max(maxHeight, product.getHeight() != null ? product.getHeight().doubleValue() : 0);
				maxWidth = Math.max(maxWidth, product.getWidth() != null ? product.getWidth().doubleValue() : 0);
				maxLength = Math.max(maxLength, product.getLength() != null ? product.getLength().doubleValue() : 0);
				hasValidProducts = true;
			} catch (IllegalArgumentException exception) {
				log.warn("ProductId inválido no item do pedido: {}", item.getProductId());
			}
		}

		if (!hasValidProducts || totalWeightGrams <= 0 || maxHeight <= 0 || maxWidth <= 0 || maxLength <= 0) {
			log.error("Pedido {} sem dados de volume válidos — produtos não encontrados no banco ou sem dimensões.",
					order.getId());
			throw new IllegalStateException(
					"Não foi possível calcular as dimensões e peso do pedido. "
							+ "Verifique se os produtos estão cadastrados com peso, altura, largura e comprimento.");
		}

		// API Melhor Envio espera peso em KG nos volumes
		totalWeightGrams = Math.max(totalWeightGrams, 100);
		double totalWeightKg = totalWeightGrams / 1000.0;
		maxHeight = Math.max(maxHeight, 16);
		maxWidth = Math.max(maxWidth, 16);
		maxLength = Math.max(maxLength, 16);

		payload.put("volumes", List.of(Map.of(
				"weight", Math.max(totalWeightKg, 0.1),
				"height", maxHeight,
				"width", maxWidth,
				"length", maxLength
		)));

		// Options — seguro, modelo fiscal, tags, etc
		Map<String, Object> options = new HashMap<>();
		options.put("insurance_value", insuranceTotal.doubleValue());
		options.put("receipt", false);
		options.put("own_hand", false);
		options.put("reverse", false);
		options.put("platform", "Ateliê Filhos de Aruanda");
		options.put("reminder", "Pedido " + order.getOrderNumber());

		options.put("tags", List.of(Map.of(
				"tag", order.getOrderNumber() != null ? order.getOrderNumber() : order.getId(),
				"url", ""
		)));

		String shippingModel = (String) seller.getOrDefault("shippingModel", "DCE");
		if ("NFE".equalsIgnoreCase(shippingModel)) {
			String invoiceKey = (String) seller.get("invoiceKey");
			if (invoiceKey != null && !invoiceKey.isBlank()) {
				options.put("invoice", Map.of("key", invoiceKey));
			}
		}
		// Para DCE (declaração de conteúdo) não enviar invoice — API gera automaticamente

		payload.put("options", options);

		return payload;
	}
}
