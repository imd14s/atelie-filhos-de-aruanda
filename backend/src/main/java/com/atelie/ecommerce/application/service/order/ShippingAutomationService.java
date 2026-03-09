package com.atelie.ecommerce.application.service.order;

import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.infrastructure.shipping.melhorenvio.MelhorEnvioClient;
import com.atelie.ecommerce.api.config.DynamicConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.List;

@Service
@Slf4j
public class ShippingAutomationService {

    private final MelhorEnvioClient melhorEnvioClient;
    private final DynamicConfigService configService;
    private final OrderRepository orderRepository;

    public ShippingAutomationService(MelhorEnvioClient melhorEnvioClient,
            DynamicConfigService configService,
            OrderRepository orderRepository) {
        this.melhorEnvioClient = melhorEnvioClient;
        this.configService = configService;
        this.orderRepository = orderRepository;
    }

    public void automateShipping(Order order) {
        if (com.atelie.ecommerce.domain.order.model.OrderStatus.PAID != order.getStatus()) {
            log.info("Pedido {} com status {}. Automação de frete aguardando confirmação de pagamento.", 
                    order.getId(), order.getStatus());
            return;
        }

        if (!"Melhor Envio".equalsIgnoreCase(order.getShippingProvider())) {
            log.info("Provedor de frete {} não suporta automação automática.", order.getShippingProvider());
            return;
        }

        String token = configService.getString("MELHOR_ENVIO_TOKEN");
        if (token == null || token.isBlank()) {
            log.warn("Token do Melhor Envio não configurado. Automação de etiqueta ignorada.");
            return;
        }

        try {
            // 1. Checkout (Compra a etiqueta)
            if (order.getShippingIdExternal() == null) {
                log.warn("ID externo de frete não encontrado para o pedido {}", order.getId());
                return;
            }

            Map<String, Object> checkoutPayload = Map.of("orders", List.of(order.getShippingIdExternal()));
            melhorEnvioClient.checkout(token, checkoutPayload);
            log.info("Etiqueta comprada para o pedido {}", order.getId());

            // 2. Gerar Impressão / PDF
            Map<String, Object> printPayload = Map.of("orders", List.of(order.getShippingIdExternal()));
            Map<String, Object> printResult = melhorEnvioClient.generatePrint(token, printPayload);

            if (printResult.containsKey("url")) {
                order.setLabelUrlMe((String) printResult.get("url"));
            }

            // 3. Definir expiração conforme política (Default 30 dias)
            long retentionDays = configService.getLong("DOCUMENT_RETENTION_DAYS", 30L);
            order.setDocumentExpiryDate(Instant.now().plus(retentionDays, ChronoUnit.DAYS));

            orderRepository.save(order);

        } catch (Exception e) {
            log.error("Falha na automação de frete para o pedido {}", order.getId(), e);
        }
    }
}
