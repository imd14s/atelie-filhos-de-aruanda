package com.atelie.ecommerce.infrastructure.shipping.melhorenvio.adapter;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.atelie.ecommerce.application.service.shipping.MelhorEnvioAuthService;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.shipping.gateway.ShippingGateway;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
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

	@Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.StaffNotificationService staffNotificationService;
	@Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.AlertDeduplicationService alertDeduplicationService;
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
			sendShippingLabelFailedAlert(shippingExternalId, "Melhor Envio", exception.getMessage());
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

	private void sendShippingLabelFailedAlert(String orderId, String provider, String reason) {
		if (staffNotificationService == null || alertDeduplicationService == null) {
			return;
		}
		String alertKey = "SHIPPING_LABEL_FAILED:" + (orderId == null ? "NA" : orderId);
		if (!alertDeduplicationService.shouldSend(alertKey, com.atelie.ecommerce.application.service.notification.AlertDeduplicationService.P2_WINDOW,
				System.currentTimeMillis())) {
			return;
		}
		try {
			java.util.Map<String, Object> context = new java.util.HashMap<>();
			context.put("order_id", orderId == null ? "" : orderId);
			context.put("provider", provider == null ? "" : provider);
			context.put("reason", reason == null ? "" : reason);
			staffNotificationService.notifyStaff(
					com.atelie.ecommerce.domain.notification.model.StaffNotificationType.SHIPPING_LABEL_FAILED, context);
		} catch (Exception ignored) {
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

		String sellerCep = (String) seller.get("cep");
		if (sellerCep == null || sellerCep.trim().isEmpty()) {
			throw new IllegalStateException("CEP do vendedor não configurado. Configure MELHOR_ENVIO_SELLER no dashboard.");
		}

		payload.put("from", MelhorEnvioPayloadBuilder.buildFrom(seller, sellerCep));
		payload.put("to", MelhorEnvioPayloadBuilder.buildToFromOrder(order));

		BigDecimal[] insuranceRef = { BigDecimal.ZERO };
		payload.put("products", MelhorEnvioPayloadBuilder.buildProducts(order, insuranceRef));

		payload.put("volumes", MelhorEnvioPayloadBuilder.buildVolumes(order, productRepository));

		payload.put("options", MelhorEnvioPayloadBuilder.buildOptions(order, seller, insuranceRef[0]));

		return payload;
	}
}
