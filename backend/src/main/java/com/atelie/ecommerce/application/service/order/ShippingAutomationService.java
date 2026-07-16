package com.atelie.ecommerce.application.service.order;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.domain.shipping.gateway.ShippingGateway;

@Service
public class ShippingAutomationService {

	private static final Logger log = LoggerFactory.getLogger(ShippingAutomationService.class);

	private final ShippingGateway shippingGateway;
	private final DynamicConfigService configService;
	private final OrderRepository orderRepository;

	public ShippingAutomationService(ShippingGateway shippingGateway, DynamicConfigService configService,
			OrderRepository orderRepository) {
		this.shippingGateway = shippingGateway;
		this.configService = configService;
		this.orderRepository = orderRepository;
	}

	public void automateShipping(Order order) {
		if (com.atelie.ecommerce.domain.order.model.OrderStatus.PAID != order.getStatus()) {
			log.info("Pedido {} com status {}. Automação de frete aguardando confirmação de pagamento.", order.getId(),
					order.getStatus());
			return;
		}

		if (!"Melhor Envio".equalsIgnoreCase(order.getShippingProvider())) {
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

		boolean automationEnabled = configService.getBoolean("MELHOR_ENVIO_AUTOMATION_ENABLED", false);
		if (!automationEnabled) {
			log.info("Automação de frete desativada por configuração (MELHOR_ENVIO_AUTOMATION_ENABLED=false).");
			return;
		}

		try {
			// 1. Verificar se precisa adicionar ao carrinho (se não tiver ID externo)
			if (order.getShippingIdExternal() == null) {
				log.info("ID externo de frete não encontrado para o pedido {}. Adicionando ao carrinho...",
						order.getId());

				Map<String, Object> defaultSeller = new HashMap<>();
				defaultSeller.put("name", "Ateliê Filhos de Aruanda");
				defaultSeller.put("email", "contato@ateliefilhosdearuanda.com.br");
				defaultSeller.put("cep", "");

				var sellerData = configService.getMap("MELHOR_ENVIO_SELLER", defaultSeller);
				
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
		}
	}
}
