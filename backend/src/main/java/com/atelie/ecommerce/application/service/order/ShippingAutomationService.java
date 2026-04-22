package com.atelie.ecommerce.application.service.order;


import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.application.service.shipping.MelhorEnvioAuthService;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.infrastructure.shipping.melhorenvio.MelhorEnvioClient;
import lombok.extern.slf4j.Slf4j;
@Service
@Slf4j
public class ShippingAutomationService {

    private final MelhorEnvioClient melhorEnvioClient;
    private final DynamicConfigService configService;
    private final OrderRepository orderRepository;
    private final MelhorEnvioAuthService authService;

    public ShippingAutomationService(MelhorEnvioClient melhorEnvioClient,
            DynamicConfigService configService,
            OrderRepository orderRepository,
            MelhorEnvioAuthService authService) {
        this.melhorEnvioClient = melhorEnvioClient;
        this.configService = configService;
        this.orderRepository = orderRepository;
        this.authService = authService;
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

        if (order.getShippingServiceId() == null || order.getShippingServiceId().isBlank()) {
            log.warn("Pedido {} sem shippingServiceId configurado. Automação ignorada.", order.getId());
            return;
        }

        if (order.getItems() == null || order.getItems().isEmpty()) {
            log.warn("Pedido {} sem itens. Automação ignorada.", order.getId());
            return;
        }

        String providerName = "Melhor Envio";
        String token;
        String baseUrl;
        try {
            token = authService.getValidToken(providerName);
            baseUrl = authService.getBaseUrl(providerName);
        } catch (Exception e) {
            log.warn("Falha ao obter token válido para Melhor Envio. Automação de etiqueta ignorada: {}", e.getMessage());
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
                from.put("postal_code", seller.getOrDefault("cep", "01001-000"));
                cartPayload.put("from", from);
                
                // Destinatário (Cliente)
                Map<String, Object> recipientData = new HashMap<>();
                recipientData.put("name", order.getCustomerName() != null ? order.getCustomerName() : "");
                recipientData.put("email", order.getCustomerEmail() != null ? order.getCustomerEmail() : "");
                recipientData.put("phone", order.getUserId() != null ? order.getUserId().toString() : ""); // ID convertida para String
                recipientData.put("document", order.getCustomerDocument() != null ? order.getCustomerDocument() : "");
                recipientData.put("address", order.getShippingStreet() != null ? order.getShippingStreet() : "");
                recipientData.put("number", order.getShippingNumber() != null ? order.getShippingNumber() : "");
                recipientData.put("district", order.getShippingNeighborhood() != null ? order.getShippingNeighborhood() : "");
                recipientData.put("city", order.getShippingCity() != null ? order.getShippingCity() : "");
                recipientData.put("state_abbr", order.getShippingState() != null ? order.getShippingState() : "");
                recipientData.put("postal_code", order.getShippingZipCode() != null ? order.getShippingZipCode() : "");
                cartPayload.put("to", recipientData);

                // Produtos
                List<Map<String, Object>> products = order.getItems().stream().map(item -> {
                    Map<String, Object> productData = new HashMap<>();
                    productData.put("name", item.getProductName());
                    productData.put("quantity", item.getQuantity());
                    productData.put("unitary_value", item.getPrice());
                    return productData;
                }).collect(Collectors.toList());
                cartPayload.put("products", products);

                // Volumes 
                cartPayload.put("volumes", List.of(Map.of(
                        "weight", 1, // kg
                        "width", 15, // cm
                        "height", 15,
                        "length", 15
                )));

                Map<String, Object> cartResponse = melhorEnvioClient.addToCart(baseUrl, token, cartPayload);
                if (cartResponse.containsKey("id")) {
                    order.setShippingIdExternal((String) cartResponse.get("id"));
                    log.info("Pedido {} adicionado ao carrinho Melhor Envio. ID: {}", order.getId(), order.getShippingIdExternal());
                } else {
                    log.error("Falha ao adicionar ao carrinho Melhor Envio para o pedido {}", order.getId());
                    return;
                }
            }

            // 2. Checkout (Compra a etiqueta)
            if (order.getShippingIdExternal() != null) {
                Map<String, Object> checkoutPayload = Map.of("orders", List.of(order.getShippingIdExternal()));
                melhorEnvioClient.checkout(baseUrl, token, checkoutPayload);
                log.info("Etiqueta comprada para o pedido {}", order.getId());

                // 2. Gerar Impressão / PDF
                Map<String, Object> printPayload = Map.of("orders", List.of(order.getShippingIdExternal()));
                Map<String, Object> printResult = melhorEnvioClient.generatePrint(baseUrl, token, printPayload);

                if (printResult != null && printResult.containsKey("url")) {
                    order.setLabelUrlMe((String) printResult.get("url"));
                }
            }

            // 3. Definir expiração conforme política (Default 30 dias)
            long retentionDays = configService.getLong("DOCUMENT_RETENTION_DAYS", 30L);
            order.setDocumentExpiryDate(OffsetDateTime.now().plusDays(retentionDays));

            orderRepository.save(order);

        } catch (Exception e) {
            log.error("Falha na automação de frete para o pedido {}: {}", order.getId(), e.getMessage());
        }
    }
}
