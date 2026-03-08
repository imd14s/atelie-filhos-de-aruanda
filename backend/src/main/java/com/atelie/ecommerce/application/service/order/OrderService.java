package com.atelie.ecommerce.application.service.order;

import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.api.order.dto.CreateOrderItemRequest;
import com.atelie.ecommerce.api.order.dto.CreateOrderRequest;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.application.service.fiscal.InvoiceService;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.inventory.MovementType;
import com.atelie.ecommerce.domain.order.OrderStatus;
import com.atelie.ecommerce.infrastructure.persistence.order.OrderEntity;
import com.atelie.ecommerce.infrastructure.persistence.order.OrderItemEntity;
import com.atelie.ecommerce.infrastructure.persistence.order.OrderRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.atelie.ecommerce.api.serviceengine.ServiceResult;
import com.atelie.ecommerce.application.service.payment.PaymentService;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final com.atelie.ecommerce.infrastructure.persistence.auth.UserRepository userRepository;
    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;
    private final InventoryService inventoryService;
    private final com.atelie.ecommerce.application.service.audit.AuditService auditService;
    private final CommunicationService communicationService;
    private final InvoiceService invoiceService;
    private final ShippingAutomationService shippingAutomationService;
    private final PaymentService paymentService;

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    public OrderService(OrderRepository orderRepository,
            com.atelie.ecommerce.infrastructure.persistence.auth.UserRepository userRepository,
            ProductRepository productRepository,
            ProductVariantRepository variantRepository,
            InventoryService inventoryService,
            com.atelie.ecommerce.application.service.audit.AuditService auditService,
            CommunicationService communicationService,
            InvoiceService invoiceService,
            ShippingAutomationService shippingAutomationService,
            PaymentService paymentService) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.variantRepository = variantRepository;
        this.inventoryService = inventoryService;
        this.auditService = auditService;
        this.communicationService = communicationService;
        this.invoiceService = invoiceService;
        this.shippingAutomationService = shippingAutomationService;
        this.paymentService = paymentService;
    }

    @Transactional
    public OrderEntity processMarketplaceOrder(String source, String externalId, String customerName,
            String customerEmail, String status,
            BigDecimal totalAmount, List<CreateOrderItemRequest> items) {
        // Idempotency check
        java.util.Optional<OrderEntity> existing = orderRepository.findByExternalIdAndSource(externalId, source);
        if (existing.isPresent()) {
            OrderEntity current = existing.get();
            // Update status if changed, but don't re-process stock
            if (!current.getStatus().equals(status)) {
                current.setStatus(status);
                orderRepository.save(current);
                auditService.log(
                        com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditAction.UPDATE,
                        com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditResource.ORDER,
                        current.getId().toString(),
                        "Marketplace Order status updated to " + status);
            }
            return current;
        }

        // New Order
        OrderEntity order = new OrderEntity();
        order.setId(UUID.randomUUID());
        order.setSource(source);
        order.setExternalId(externalId);
        order.setCustomerName(customerName);
        order.setCustomerEmail(customerEmail);
        order.setStatus(status);
        order.setCreatedAt(Instant.now());
        order.setTotalAmount(totalAmount);

        List<OrderItemEntity> orderItems = new ArrayList<>();

        for (CreateOrderItemRequest itemReq : items) {
            ProductEntity product = productRepository.findById(itemReq.productId())
                    .orElse((ProductEntity) null); // Allow missing products for external orders, but log it

            if (product == null) {
                // If product is not linked locally, create a placeholder item if needed, but we
                // can't deduct stock
                org.slf4j.LoggerFactory.getLogger(OrderService.class)
                        .warn("Product unlinked in ML Order. Skipping stock deduction for ML item.");
                continue;
            }

            UUID targetVariantId = itemReq.variantId();
            ProductVariantEntity variant = null;

            if (targetVariantId != null) {
                variant = variantRepository.findById(targetVariantId).orElse(null);
            } else {
                var variants = variantRepository.findByProductId(product.getId());
                if (!variants.isEmpty()) {
                    variant = variants.get(0);
                    targetVariantId = variant.getId();
                }
            }

            if (targetVariantId != null && variant != null) {
                // Deduct stock directly from variant (Source of Truth)
                int currentVStock = variant.getStockQuantity() != null ? variant.getStockQuantity() : 0;
                variant.setStockQuantity(currentVStock - itemReq.quantity());
                variantRepository.save(variant);

                // Audit log
                inventoryService.addMovement(
                        targetVariantId,
                        MovementType.OUT,
                        itemReq.quantity(),
                        "Sale Order " + order.getId() + " (" + source + ")",
                        order.getId().toString());
            }

            BigDecimal itemPrice = (variant != null && variant.getPrice() != null) ? variant.getPrice()
                    : product.getPrice();
            BigDecimal itemTotal = itemPrice.multiply(new BigDecimal(itemReq.quantity()));

            OrderItemEntity itemEntity = new OrderItemEntity();
            itemEntity.setId(UUID.randomUUID());
            itemEntity.setOrder(order);
            itemEntity.setProduct(product);
            itemEntity.setVariant(variant);
            itemEntity.setQuantity(itemReq.quantity());
            itemEntity.setUnitPrice(itemPrice);
            itemEntity.setTotalPrice(itemTotal);

            orderItems.add(itemEntity);
        }

        order.setItems(orderItems);
        OrderEntity saved = orderRepository.save(order);

        auditService.log(
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditAction.CREATE,
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditResource.ORDER,
                saved.getId().toString(),
                "Marketplace Order imported from " + source + " for " + customerName);

        return saved;
    }

    @Transactional
    public OrderEntity createOrder(CreateOrderRequest request) {
        OrderEntity order = new OrderEntity();
        order.setId(UUID.randomUUID());
        order.setSource(request.source());
        order.setExternalId(request.externalId() != null ? request.externalId() : order.getId().toString());
        order.setCustomerName(request.customerName());
        order.setCustomerEmail(request.customerEmail());
        order.setStatus(OrderStatus.PENDING.name());
        order.setCreatedAt(Instant.now());

        if (request.userId() != null) {
            userRepository.findById(request.userId()).ifPresent(order::setUser);
        }

        List<OrderItemEntity> items = new ArrayList<>();
        BigDecimal totalOrder = BigDecimal.ZERO;

        for (CreateOrderItemRequest itemReq : request.items()) {
            ProductEntity product = productRepository.findById(itemReq.productId())
                    .orElseThrow(() -> new NotFoundException("Product not found: " + itemReq.productId()));

            if (Boolean.FALSE.equals(product.getActive())) {
                throw new IllegalStateException("O produto '" + product.getName() + "' não está mais disponível.");
            }

            // --- CORREÇÃO DA LÓGICA DE VARIANTE ---
            UUID targetVariantId = itemReq.variantId();
            ProductVariantEntity variant;

            if (targetVariantId != null) {
                // Captura o ID em variável final para usar na lambda
                final UUID lookupId = targetVariantId;
                variant = variantRepository.findById(targetVariantId)
                        .orElseThrow(() -> new NotFoundException("Variante não encontrada: " + lookupId));
            } else {
                // Fallback: Tenta achar a variante default criada na migração
                var variants = variantRepository.findByProductId(product.getId());
                if (!variants.isEmpty()) {
                    variant = variants.get(0); // Pega a primeira/default
                    targetVariantId = variant.getId(); // Atualiza o ID alvo
                } else {
                    throw new IllegalStateException("Produto sem variantes cadastradas. Impossível baixar estoque.");
                }
            }

            // Baixa estoque na VARIANTE correta (Verdade Única)
            int currentVStock = variant.getStockQuantity() != null ? variant.getStockQuantity() : 0;
            variant.setStockQuantity(currentVStock - itemReq.quantity());
            variantRepository.save(variant);

            // Audit log
            inventoryService.addMovement(
                    targetVariantId,
                    MovementType.OUT,
                    itemReq.quantity(),
                    "Sale Order " + order.getId(),
                    order.getId().toString());

            // Preço: Usa o da variante se existir, senão usa do produto pai
            BigDecimal finalPrice = (variant.getPrice() != null) ? variant.getPrice() : product.getPrice();
            BigDecimal itemTotal = finalPrice.multiply(new BigDecimal(itemReq.quantity()));
            totalOrder = totalOrder.add(itemTotal);

            OrderItemEntity itemEntity = new OrderItemEntity();
            itemEntity.setId(UUID.randomUUID());
            itemEntity.setOrder(order);
            itemEntity.setProduct(product);
            itemEntity.setVariant(variant);
            itemEntity.setQuantity(itemReq.quantity());
            itemEntity.setUnitPrice(finalPrice);
            itemEntity.setTotalPrice(itemTotal);

            items.add(itemEntity);
        }

        order.setTotalAmount(totalOrder);
        order.setItems(items);

        // --- DADOS DE FRETE ---
        order.setShippingStreet(request.shippingStreet());
        order.setShippingNumber(request.shippingNumber());
        order.setShippingComplement(request.shippingComplement());
        order.setShippingNeighborhood(request.shippingNeighborhood());
        order.setShippingCity(request.shippingCity());
        order.setShippingState(request.shippingState());
        order.setShippingZipCode(request.shippingZipCode());
        order.setShippingCost(request.shippingCost());
        order.setShippingProvider(request.shippingProvider());
        order.setPaymentMethod(request.paymentMethod());
        order.setDiscount(request.discount() != null ? request.discount() : BigDecimal.ZERO);

        OrderEntity saved = orderRepository.save(order);

        auditService.log(
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditAction.CREATE,
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditResource.ORDER,
                saved.getId().toString(),
                "Order created via " + request.source() + " for " + request.customerName());

        return saved;
    }

    @Transactional
    public void approveOrder(UUID orderId) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado"));

        if (!OrderStatus.PENDING.name().equals(order.getStatus())) {
            throw new IllegalStateException("Pedido não está pendente");
        }
        order.setStatus(OrderStatus.PAID.name());
        orderRepository.save(order);

        auditService.log(
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditAction.UPDATE,
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditResource.ORDER,
                orderId.toString(),
                "Order approved (PAID)");

        // Send confirmation email
        if (order.getCustomerEmail() != null) {
            String productNames = order.getItems().stream()
                    .map(item -> item.getProduct() != null ? item.getProduct().getName() : "Produto Excluído")
                    .collect(java.util.stream.Collectors.joining(", "));

            String formattedTotal = order.getTotalAmount() != null ? String.format("R$ %.2f", order.getTotalAmount()) : "R$ 0,00";

            communicationService.sendAutomation(
                    AutomationType.ORDER_CONFIRM,
                    order.getCustomerEmail(),
                    Map.of(
                            "customer_name", order.getCustomerName(),
                            "name", order.getCustomerName(),
                            "order_id", order.getExternalId(),
                            "product_name", productNames,
                            "total_amount", formattedTotal));
        }

        // Trigger automatisations
        invoiceService.emitInvoiceForOrder(orderId);
        shippingAutomationService.automateShipping(order);
    }

    @Transactional
    public void markAsShipped(UUID orderId) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado"));

        // Permite enviar se estiver PAGO. (Poderia permitir PENDENTE se for manual, mas
        // vamos forçar fluxo correto)
        if (!OrderStatus.PAID.name().equals(order.getStatus())) {
            throw new IllegalStateException("Pedido precisa estar PAGO para ser enviado");
        }
        order.setStatus(OrderStatus.SHIPPED.name());
        orderRepository.save(order);

        auditService.log(
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditAction.UPDATE,
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditResource.ORDER,
                orderId.toString(),
                "Order marked as SHIPPED");

        // Disparar e-mail de notificação de envio
        if (order.getCustomerEmail() != null) {
            communicationService.sendAutomation(
                    com.atelie.ecommerce.domain.marketing.model.AutomationType.ORDER_SHIPPED,
                    order.getCustomerEmail(),
                    Map.of(
                            "customer_name", order.getCustomerName(),
                            "order_id", order.getExternalId(),
                            "tracking_url", order.getTrackingCode() != null ? order.getTrackingCode() : "Disponível no site"
                    )
            );
        }
    }

    @Transactional
    public void markAsOutForDelivery(UUID orderId) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado"));

        if (!OrderStatus.SHIPPED.name().equals(order.getStatus())) {
            throw new IllegalStateException("Pedido precisa estar ENVIADO para sair para entrega");
        }
        order.setStatus(OrderStatus.OUT_FOR_DELIVERY.name());
        orderRepository.save(order);

        auditService.log(
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditAction.UPDATE,
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditResource.ORDER,
                orderId.toString(),
                "Order marked as OUT_FOR_DELIVERY");

        // Disparar e-mail de notificação
        if (order.getCustomerEmail() != null) {
            communicationService.sendAutomation(
                    AutomationType.ORDER_OUT_FOR_DELIVERY,
                    order.getCustomerEmail(),
                    Map.of(
                            "customer_name", order.getCustomerName(),
                            "order_id", order.getExternalId(),
                            "tracking_url", order.getTrackingCode() != null ? order.getTrackingCode() : "Acompanhe no site"
                    )
            );
        }
    }

    @Transactional
    public void markAsDelivered(UUID orderId) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado"));

        if (!OrderStatus.SHIPPED.name().equals(order.getStatus()) && !OrderStatus.OUT_FOR_DELIVERY.name().equals(order.getStatus())) {
            throw new IllegalStateException("Pedido precisa estar ENVIADO ou SAIU PARA ENTREGA para ser marcado como entregue");
        }
        order.setStatus(OrderStatus.DELIVERED.name());
        orderRepository.save(order);

        auditService.log(
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditAction.UPDATE,
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditResource.ORDER,
                orderId.toString(),
                "Order marked as DELIVERED (Finalized)");

        // Disparar e-mail de notificação de entrega
        if (order.getCustomerEmail() != null) {
            communicationService.sendAutomation(
                    AutomationType.ORDER_DELIVERED,
                    order.getCustomerEmail(),
                    Map.of(
                            "customer_name", order.getCustomerName(),
                            "order_id", order.getExternalId()
                    )
            );
        }
    }

    @Transactional
    public void cancelOrder(UUID orderId, String reason) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado"));

        // Se já foi pago ou enviado, lógica de estorno seria necessária (simplificado
        // aqui)
        if (OrderStatus.CANCELED.name().equals(order.getStatus()))
            return;

        // Estorno de estoque
        for (OrderItemEntity item : order.getItems()) {
            ProductVariantEntity variant = item.getVariant();
            if (variant != null) {
                // Restore stock directly to variant
                int currentVStock = variant.getStockQuantity() != null ? variant.getStockQuantity() : 0;
                variant.setStockQuantity(currentVStock + item.getQuantity());
                variantRepository.save(variant);

                // Audit log
                inventoryService.addMovement(variant.getId(), MovementType.IN, item.getQuantity(),
                        "Order Cancelled: " + reason, orderId.toString());
            }
        }

        // --- NOVO: Lógica de Estorno Automático ---
        if (OrderStatus.PAID.name().equals(order.getStatus()) && order.getPaymentExternalId() != null) {
            try {
                ServiceResult refundResult = paymentService.refundPayment(order.getPaymentExternalId(), order.getTotalAmount());
                if (refundResult.success()) {
                    String refundId = (String) refundResult.payload().get("refund_id");
                    order.setRefundId(refundId);
                    auditService.log(
                            com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditAction.UPDATE,
                            com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditResource.ORDER,
                            orderId.toString(),
                            "Automated refund requested. Refund ID: " + refundId);
                } else {
                    log.error("[REFUND-ERROR] Falha no estorno automático para o pedido {}: {}", orderId, refundResult.error());
                }
            } catch (Exception e) {
                log.error("[REFUND-ERROR] Exceção ao processar estorno para o pedido {}", orderId, e);
            }
        }

        order.setStatus(OrderStatus.CANCELED.name());
        order.setCancelReason(reason);
        orderRepository.save(order);

        auditService.log(
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditAction.UPDATE,
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditResource.ORDER,
                orderId.toString(),
                "Order canceled. Reason: " + reason);

        // Disparar e-mail de notificação de cancelamento
        if (order.getCustomerEmail() != null) {
            communicationService.sendAutomation(
                    AutomationType.ORDER_CANCELLED,
                    order.getCustomerEmail(),
                    Map.of(
                            "customer_name", order.getCustomerName(),
                            "order_id", order.getExternalId(),
                            "reason", reason != null ? reason : "Não informado"
                    )
            );
        }
    }

    @Transactional(readOnly = true)
    public Page<OrderEntity> getAllOrders(Pageable pageable) {
        return orderRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public List<OrderEntity> getUserOrders(UUID userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public OrderEntity getOrderById(UUID id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado: " + id));
    }

    @Transactional
    public void updatePaymentInfo(UUID orderId, String paymentExternalId) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado"));
        order.setPaymentExternalId(paymentExternalId);
        orderRepository.save(order);
    }
}
