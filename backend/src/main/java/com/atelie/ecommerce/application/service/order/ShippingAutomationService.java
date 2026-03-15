package com.atelie.ecommerce.application.service.order;

import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.infrastructure.shipping.melhorenvio.MelhorEnvioClient;
import com.atelie.ecommerce.api.config.DynamicConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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

        boolean automationEnabled = configService.getBoolean("MELHOR_ENVIO_AUTOMATION_ENABLED", false);
        if (!automationEnabled) {
            log.info("Automação de frete desativada por configuração (MELHOR_ENVIO_AUTOMATION_ENABLED=false).");
            return;
        }

        try {
            // 1. Verificar se precisa adicionar ao carrinho (se não tiver ID externo)
            if (order.getShippingIdExternal() == null) {
                log.info("ID externo de frete não encontrado para o pedido {}. Adicionando ao carrinho Melhor Envio...", order.getId());
                
                // Preparar payload para add to cart
                Map<String, Object> cartPayload = new HashMap<>();
                cartPayload.put("service", Integer.parseInt(order.getShippingServiceId()));

                // 1.1 Buscar dados do remetente (Seller) da configuração
                var seller = configService.getMap("MELHOR_ENVIO_SELLER", Map.of(
                        "name", "Ateliê Filhos de Aruanda",
                        "email", "contato@ateliefilhosdearuanda.com.br",
                        "cep", "01001-000" // Exemplo
                ));

                // Remetente (Ateliê/Seller)
                cartPayload.put("from", Map.of(
                        "name", seller.get("name"),
                        "email", seller.get("email"),
                        "phone", seller.getOrDefault("phone", ""),
                        "document", seller.getOrDefault("document", ""),
                        "address", seller.getOrDefault("address", ""),
                        "number", seller.getOrDefault("number", ""),
                        "district", seller.getOrDefault("district", ""),
                        "city", seller.getOrDefault("city", ""),
                        "state_abbr", seller.getOrDefault("state", ""),
                        "postal_code", seller.get("cep")
                ));
                
                // Destinatário (Cliente)
                cartPayload.put("to", Map.of(
                        "name", order.getCustomerName(),
                        "email", order.getCustomerEmail(),
                        "phone", order.getUserId(), // Fallback ou campo de telefone se existir
                        "document", order.getCustomerDocument() != null ? order.getCustomerDocument() : "",
                        "address", order.getShippingStreet(),
                        "number", order.getShippingNumber(),
                        "district", order.getShippingNeighborhood(),
                        "city", order.getShippingCity(),
                        "state_abbr", order.getShippingState(),
                        "postal_code", order.getShippingZipCode()
                ));

                // Produtos
                List<Map<String, Object>> products = order.getItems().stream().map(item -> {
                    Map<String, Object> p = new HashMap<>();
                    p.put("name", item.getProductName());
                    p.put("quantity", item.getQuantity());
                    p.put("unitary_value", item.getPrice());
                    return p;
                }).collect(Collectors.toList());
                cartPayload.put("products", products);

                // Volumes (simplificado para 1 volume por enquanto, ou lógica de cubagem)
                // Usando valores padrão seguros se não houver cubagem
                cartPayload.put("volumes", List.of(Map.of(
                        "weight", 1, // kg
                        "width", 15, // cm
                        "height", 15,
                        "length", 15
                )));

                Map<String, Object> cartResponse = melhorEnvioClient.addToCart(token, cartPayload);
                if (cartResponse.containsKey("id")) {
                    order.setShippingIdExternal((String) cartResponse.get("id"));
                    log.info("Pedido {} adicionado ao carrinho Melhor Envio. ID: {}", order.getId(), order.getShippingIdExternal());
                } else {
                    log.error("Falha ao adicionar ao carrinho Melhor Envio para o pedido {}", order.getId());
                    return;
                }
            }

            // 2. Checkout (Compra a etiqueta)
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
