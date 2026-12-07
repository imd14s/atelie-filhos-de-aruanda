package com.atelie.ecommerce.application.service.order;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.service.company.CompanyProfileService;
import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.domain.service.port.ServiceProviderConfigGateway;
import com.atelie.ecommerce.domain.shipping.gateway.ShippingGateway;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
@Transactional
public class ShippingAutomationService {

	private static final Logger log = LoggerFactory.getLogger(ShippingAutomationService.class);
	private static final ObjectMapper MAPPER = new ObjectMapper();

	private final ShippingGateway shippingGateway;
	private final DynamicConfigService configService;
	private final OrderRepository orderRepository;
	private final ServiceProviderConfigGateway providerConfigGateway;
	private final CompanyProfileService companyProfileService;

	@Value("${app.melhorenvio.seller-cep:}")
	private String defaultSellerCep;

	/**
	 * Cria o serviço.
	 *
	 * @param shippingGateway       integração de frete
	 * @param configService         configurações dinâmicas (registro de envio)
	 * @param orderRepository       pedidos
	 * @param providerConfigGateway configuração dos provedores
	 * @param companyProfileService cadastro da empresa (remetente); quando ausente
	 *                              usa só o registro de envio
	 */
	public ShippingAutomationService(ShippingGateway shippingGateway, DynamicConfigService configService,
			OrderRepository orderRepository, ServiceProviderConfigGateway providerConfigGateway,
			CompanyProfileService companyProfileService) {
		this.shippingGateway = shippingGateway;
		this.configService = configService;
		this.orderRepository = orderRepository;
		this.providerConfigGateway = providerConfigGateway;
		this.companyProfileService = companyProfileService;
	}

	/**
	 * Convenience method for backward compatibility. Defaults to automatic mode
	 * (post-payment invocation).
	 */
	public void automateShipping(Order order) {
		automateShipping(order, true);
	}

	/**
	 * Executes the shipping automation pipeline (addToCart → checkout → generate
	 * → print → fetchTracking). Called both automatically (post-payment) and
	 * manually (admin button).
	 *
	 * @param order       the order to process
	 * @param isAutomatic true when called automatically after payment;
	 *                    false when called manually by the admin
	 */
	public void automateShipping(Order order, boolean isAutomatic) {
		if (com.atelie.ecommerce.domain.order.model.OrderStatus.PAID != order.getStatus()) {
			log.info("Pedido {} com status {}. Automação de frete aguardando confirmação de pagamento.", order.getId(),
					order.getStatus());
			return;
		}

		if (!"MELHOR_ENVIO".equalsIgnoreCase(order.getShippingProvider())) {
			log.info("Provedor de frete {} não suporta automação automática.", order.getShippingProvider());
			return;
		}

		if (order.getShippingServiceId() == null || order.getShippingServiceId().isBlank()) {
			log.warn("Pedido {} sem shippingServiceId configurado. Automação ignorada.", order.getId());
			return;
		}

		if (order.getItems() == null || order.getItems().isEmpty()) {
			log.warn("Pedido {} sem itens. Automação ignorada.", order.getId());
			return;
		}

		// Only check autoGenerateLabel flag when called from the automatic
		// post-payment flow. Manual generation (admin button) always proceeds.
		if (isAutomatic) {
			boolean autoGenerateLabel = isAutoGenerateLabelEnabled();
			if (!autoGenerateLabel) {
				log.info("Automação de frete desativada (autoGenerateLabel=false).");
				return;
			}
		}

		try {
			// 1. Verificar se precisa adicionar ao carrinho (se não tiver ID externo)
			if (order.getShippingIdExternal() == null) {
				log.info("ID externo de frete não encontrado para o pedido {}. Adicionando ao carrinho...",
						order.getId());

				Map<String, Object> defaultSeller = new HashMap<>();
				defaultSeller.put("name", "Ateliê Filhos de Aruanda");
				defaultSeller.put("email", "contato@ateliefilhosdearuanda.com.br");
				defaultSeller.put("cep", defaultSellerCep);
				defaultSeller.put("phone", "");
				defaultSeller.put("document", "");
				defaultSeller.put("address", "");
				defaultSeller.put("number", "");
				defaultSeller.put("district", "");
				defaultSeller.put("city", "");
				defaultSeller.put("state", "");
				defaultSeller.put("company_document", "");
				defaultSeller.put("state_register", "ISENTO");
				defaultSeller.put("shippingModel", "DCE");

				Map<String, Object> sellerData = configService.getMap("MELHOR_ENVIO_SELLER", defaultSeller);
				if (companyProfileService != null) {
					// Remetente = cadastro único da empresa + dados exclusivos do frete.
					sellerData = companyProfileService.shippingSender(sellerData);
				}
				
				// Validar se CEP está configurado
				String sellerCep = (String) sellerData.get("cep");
				if (sellerCep == null || sellerCep.trim().isEmpty()) {
					log.error("CEP do vendedor não configurado. Configure em MELHOR_ENVIO_SELLER antes de gerar etiquetas.");
					throw new IllegalStateException("CEP do vendedor não configurado. Acesse o dashboard e configure o CEP de origem.");
				}

				shippingGateway.addToCart(order, sellerData).ifPresentOrElse(externalId -> {
					order.setShippingIdExternal(externalId);
					log.info("Pedido {} adicionado ao carrinho. ID: {}", order.getId(), externalId);
				}, () -> log.error("Falha ao adicionar ao carrinho para o pedido {}", order.getId()));

				if (order.getShippingIdExternal() == null) {
					return;
				}
			}

			// 2. Checkout (Compra a etiqueta)
			if (order.getShippingIdExternal() != null) {
				boolean success = shippingGateway.checkout(order.getShippingIdExternal());
				if (success) {
					log.info("Etiqueta comprada para o pedido {}", order.getId());

					// 3. Gerar etiqueta (passo obrigatório antes da impressão)
					shippingGateway.generateLabel(order.getShippingIdExternal());

					// 4. Gerar URL de impressão
					shippingGateway.generateLabelUrl(order.getShippingIdExternal()).ifPresent(order::setLabelUrlMe);

					// 5. Capturar tracking code
					shippingGateway.fetchTrackingCode(order.getShippingIdExternal()).ifPresent(order::setTrackingCode);
				}
			}

			// 6. Definir expiração conforme política (Default 30 dias)
			long retentionDays = configService.getLong("DOCUMENT_RETENTION_DAYS", 30L);
			order.setDocumentExpiryDate(OffsetDateTime.now().plusDays(retentionDays));

			orderRepository.save(order);

		} catch (Exception exception) {
			log.error("Falha na automação de frete para o pedido {}: {}", order.getId(), exception.getMessage());
			if (!isAutomatic) {
				throw exception;
			}
		}
	}

	private boolean isAutoGenerateLabelEnabled() {
		try {
			Optional<String> configJson = providerConfigGateway.findConfigJson("MELHOR_ENVIO", "PRODUCTION");
			if (configJson.isEmpty()) {
				log.info("Config do Melhor Envio não encontrada. Automação desativada.");
				return false;
			}
			Map<String, Object> config = MAPPER.readValue(configJson.get(),
					new TypeReference<Map<String, Object>>() {});
			Object value = config.get("autoGenerateLabel");
			if (value instanceof Boolean boolValue) {
				return boolValue;
			}
			if (value instanceof String strValue) {
				return Boolean.parseBoolean(strValue);
			}
			log.info("autoGenerateLabel não configurado no provider config. Automação desativada.");
			return false;
		} catch (Exception exception) {
			log.error("Erro ao ler autoGenerateLabel do provider config: {}", exception.getMessage());
			return false;
		}
	}
}
