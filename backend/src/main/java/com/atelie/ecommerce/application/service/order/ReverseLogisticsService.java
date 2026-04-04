package com.atelie.ecommerce.application.service.order;

import com.atelie.ecommerce.infrastructure.serviceengine.ServiceOrchestrator;
import com.atelie.ecommerce.infrastructure.serviceengine.ServiceResult;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderItem;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Slf4j
public class ReverseLogisticsService {

    private final ServiceOrchestrator orchestrator;
    private final OrderRepository orderRepository;
    private final DynamicConfigService configService;

    public ReverseLogisticsService(ServiceOrchestrator orchestrator, 
                                 OrderRepository orderRepository,
                                 DynamicConfigService configService) {
        this.orchestrator = orchestrator;
        this.orderRepository = orderRepository;
        this.configService = configService;
    }

    @Transactional
    public com.atelie.ecommerce.api.order.dto.OrderReverseLabelResponse createReverseLabel(UUID orderId, Integer serviceId) {
        Order order = orderRepository.findById(orderId.toString())
                .orElseThrow(() -> new com.atelie.ecommerce.domain.exception.NotFoundException("Pedido não encontrado: " + orderId));

        log.info("[REVERSE-LOGISTICS] Iniciando geração de etiqueta reversa para pedido {}", orderId);

        Map<String, Object> request = new HashMap<>();
        request.put("action", "CREATE_REVERSE_LABEL");
        request.put("serviceId", serviceId);

        // Dados do Cliente (Remetente na Reversa)
        Map<String, Object> customer = new HashMap<>();
        customer.put("name", order.getCustomerName());
        customer.put("email", order.getCustomerEmail());
        customer.put("cep", order.getShippingZipCode());
        customer.put("address", order.getShippingStreet());
        customer.put("number", order.getShippingNumber());
        customer.put("district", order.getShippingNeighborhood());
        customer.put("city", order.getShippingCity());
        customer.put("state", order.getShippingState());
        customer.put("phone", configService.get("CUSTOMER_DEFAULT_PHONE", "11999999999"));
        customer.put("document", configService.get("CUSTOMER_DEFAULT_DOC", "00000000000"));
        request.put("customer", customer);

        // Dados do Vendedor (Destinatário na Reversa)
        Map<String, Object> seller = new HashMap<>();
        seller.put("name", configService.get("STORE_NAME", "Ateliê Filhos de Aruanda"));
        seller.put("email", configService.get("STORE_EMAIL", "contato@ateliefilhosdearuanda.com.br"));
        seller.put("phone", configService.get("STORE_PHONE", "11999999999"));
        seller.put("document", configService.get("STORE_CNPJ", "00000000000100"));
        seller.put("cep", configService.get("STORE_CEP", "01001000"));
        seller.put("address", configService.get("STORE_ADDRESS", "Rua Exemplo"));
        seller.put("number", configService.get("STORE_NUMBER", "123"));
        seller.put("district", configService.get("STORE_DISTRICT", "Centro"));
        seller.put("city", configService.get("STORE_CITY", "São Paulo"));
        seller.put("state", configService.get("STORE_STATE", "SP"));
        request.put("seller", seller);

        // Itens
        List<Map<String, Object>> items = new ArrayList<>();
        if (order.getItems() != null) {
            for (OrderItem item : order.getItems()) {
                items.add(Map.of(
                        "name", item.getProductName(),
                        "quantity", item.getQuantity(),
                        "unit_value", item.getPrice()
                ));
            }
        }
        request.put("items", items);

        // Volumes (Simplificado)
        request.put("volumes", List.of(Map.of(
                "weight", 1.0,
                "width", 20,
                "height", 20,
                "length", 20
        )));

        ServiceResult result = orchestrator.execute(ServiceType.SHIPPING, request, "PRODUCTION");

        if (result.success()) {
            String trackingCode = (String) result.payload().get("tracking_code");
            String labelUrl = (String) result.payload().get("label_url");
            if (trackingCode != null) {
                order.setReverseTrackingCode(trackingCode);
                orderRepository.save(order);
            }
            log.info("[REVERSE-LOGISTICS] Etiqueta reversa gerada com sucesso para pedido {}", orderId);
            return com.atelie.ecommerce.api.order.dto.OrderReverseLabelResponse.success(trackingCode, labelUrl);
        } else {
            String message = (String) (result.payload() != null ? result.payload().get("message") : "Erro desconhecido");
            log.error("[REVERSE-LOGISTICS] Falha ao gerar etiqueta reversa: {}", message);
            return com.atelie.ecommerce.api.order.dto.OrderReverseLabelResponse.failure(message);
        }
    }
}
