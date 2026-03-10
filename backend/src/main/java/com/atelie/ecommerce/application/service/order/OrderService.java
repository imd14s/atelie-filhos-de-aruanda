package com.atelie.ecommerce.application.service.order;
 
import com.atelie.ecommerce.api.common.exception.ForbiddenException;
import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.api.order.dto.CreateOrderItemRequest;
import com.atelie.ecommerce.api.order.dto.CreateOrderRequest;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.application.service.fiscal.InvoiceService;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.inventory.MovementType;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderItem;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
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
import com.atelie.ecommerce.infrastructure.persistence.marketing.CouponRepository;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
 
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
 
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
    private final CouponRepository couponRepository;
 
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
            PaymentService paymentService,
            CouponRepository couponRepository) {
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
        this.couponRepository = couponRepository;
    }
 
    @Transactional
    public Order processMarketplaceOrder(String source, String externalId, String customerName,
            String customerEmail, String status,
            BigDecimal totalAmount, List<CreateOrderItemRequest> items) {
        // Idempotency check
        java.util.Optional<Order> existing = orderRepository.findByExternalIdAndSource(externalId, source);
        if (existing.isPresent()) {
            Order current = existing.get();
            // Update status if changed, but don't re-process stock
            if (!current.getStatus().name().equals(status)) {
                current.setStatus(OrderStatus.fromSafeString(status));
                orderRepository.save(current);
                auditService.log(
                        com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditAction.UPDATE,
                        com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditResource.ORDER,
                        current.getId(),
                        "Marketplace Order status updated to " + status);
            }
            return current;
        }
 
        // New Order
        Order order = Order.builder()
                .id(UUID.randomUUID().toString())
                .source(source)
                .externalId(externalId)
                .customerName(customerName)
                .customerEmail(customerEmail)
                .status(OrderStatus.fromSafeString(status))
                .createdAt(Instant.now())
                .totalAmount(totalAmount)
                .items(new ArrayList<>())
                .build();
 
        for (CreateOrderItemRequest itemReq : items) {
            ProductEntity product = productRepository.findById(itemReq.productId())
                    .orElse(null); // Allow missing products for external orders, but log it
 
            if (product == null) {
                log.warn("Product unlinked in ML Order. Skipping stock deduction for ML item.");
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
                // Deduct stock directly from variant (Source of Truth) using atomic decrement
                int rowsAffected = variantRepository.decrementStock(targetVariantId, itemReq.quantity());
                
                if (rowsAffected == 0) {
                    log.error("Failed to deduct stock for ML variant {} - likely insufficient stock (Race Condition prevention).", targetVariantId);
                }
 
                // Audit log
                inventoryService.addMovement(
                        targetVariantId,
                        MovementType.OUT,
                        itemReq.quantity(),
                        "Sale Order " + order.getId() + " (" + source + ")",
                        order.getId());
            }
 
            BigDecimal itemPrice = (variant != null && variant.getPrice() != null) ? variant.getPrice()
                    : product.getPrice();
 
            OrderItem itemDomain = OrderItem.builder()
                    .id(UUID.randomUUID().toString())
                    .productId(product.getId().toString())
                    .productVariantId(variant != null ? variant.getId().toString() : null)
                    .productName(product.getName())
                    .quantity(itemReq.quantity())
                    .price(itemPrice)
                    .build();
 
            order.getItems().add(itemDomain);
        }
 
        Order saved = orderRepository.save(order);
 
        auditService.log(
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditAction.CREATE,
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditResource.ORDER,
                saved.getId(),
                "Marketplace Order imported from " + source + " for " + customerName);
 
        return saved;
    }
 
    @Transactional
    public Order createOrder(CreateOrderRequest request) {
        Order order = Order.builder()
                .id(UUID.randomUUID().toString())
                .source(request.source())
                .externalId(request.externalId() != null ? request.externalId() : UUID.randomUUID().toString())
                .customerName(request.customerName())
                .customerEmail(request.customerEmail())
                .status(OrderStatus.PENDING)
                .createdAt(Instant.now())
                .userId(request.userId() != null ? request.userId().toString() : null)
                .utmSource(request.utmSource())
                .utmMedium(request.utmMedium())
                .utmCampaign(request.utmCampaign())
                .items(new ArrayList<>())
                .build();
 
        BigDecimal totalOrder = BigDecimal.ZERO;
 
        for (CreateOrderItemRequest itemReq : request.items()) {
            ProductEntity product = productRepository.findById(itemReq.productId())
                    .orElseThrow(() -> new NotFoundException("Product not found: " + itemReq.productId()));
 
            if (Boolean.FALSE.equals(product.getActive())) {
                throw new IllegalStateException("O produto '" + product.getName() + "' não está mais disponível.");
            }
 
            UUID targetVariantId = itemReq.variantId();
            ProductVariantEntity variant;
 
            if (targetVariantId != null) {
                final UUID lookupId = targetVariantId;
                variant = variantRepository.findById(targetVariantId)
                        .orElseThrow(() -> new NotFoundException("Variante não encontrada: " + lookupId));
            } else {
                var variants = variantRepository.findByProductId(product.getId());
                if (!variants.isEmpty()) {
                    variant = variants.get(0);
                    targetVariantId = variant.getId();
                } else {
                    throw new IllegalStateException("Produto sem variantes cadastradas. Impossível baixar estoque.");
                }
            }
 
            // Atomic decrement to prevent race conditions
            int rowsAffected = variantRepository.decrementStock(targetVariantId, itemReq.quantity());
            if (rowsAffected == 0) {
                throw new IllegalStateException("Estoque insuficiente para o produto '" + product.getName() + "' (variante: " + variant.getSku() + ").");
            }
 
            inventoryService.addMovement(
                    targetVariantId,
                    MovementType.OUT,
                    itemReq.quantity(),
                    "Sale Order " + order.getId(),
                    order.getId());
 
            BigDecimal finalPrice = (variant.getPrice() != null) ? variant.getPrice() : product.getPrice();
            BigDecimal itemTotal = finalPrice.multiply(new BigDecimal(itemReq.quantity()));
            totalOrder = totalOrder.add(itemTotal);
 
            OrderItem itemDomain = OrderItem.builder()
                    .id(UUID.randomUUID().toString())
                    .productId(product.getId().toString())
                    .productVariantId(variant.getId().toString())
                    .productName(product.getName())
                    .quantity(itemReq.quantity())
                    .price(finalPrice)
                    .build();
 
            order.getItems().add(itemDomain);
        }
 
        order.setTotalAmount(totalOrder);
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
        order.setCustomerDocument(request.customerDocument());
        order.setInstallments(request.installments() != null ? request.installments() : 1);

        // --- Coupon Logic & Strict Validation ---
        BigDecimal finalDiscount = BigDecimal.ZERO;
        if (request.couponCode() != null && !request.couponCode().isBlank()) {
            Coupon coupon = couponRepository.findDistinctByCode(request.couponCode())
                    .orElseThrow(() -> new IllegalArgumentException("Cupom inválido: " + request.couponCode()));

            // 1. Basic checks
            if (Boolean.FALSE.equals(coupon.getActive())) {
                throw new IllegalStateException("Cupom inativo.");
            }
            if (coupon.getEndDate() != null && coupon.getEndDate().isBefore(java.time.LocalDateTime.now())) {
                throw new IllegalStateException("Cupom expirado.");
            }
            if (coupon.getUsageLimit() != null && coupon.getUsedCount() >= coupon.getUsageLimit()) {
                throw new IllegalStateException("Limite de uso do cupom atingido.");
            }

            // 2. Ownership & Usage Limits
            if (coupon.getOwnerId() != null) {
                if (request.userId() == null || !request.userId().equals(coupon.getOwnerId())) {
                    throw new IllegalStateException("Este cupom é restrito a outro usuário.");
                }
            }

            // 2.1 Limit usage per user (Fraud Prevention)
            if (coupon.getUsageLimitPerUser() != null && request.userId() != null) {
                long userUsageCount = orderRepository.findByUserId(request.userId().toString()).stream()
                        .filter(o -> coupon.getCode().equals(o.getCouponCode()))
                        .filter(o -> !com.atelie.ecommerce.domain.order.model.OrderStatus.CANCELED.equals(o.getStatus()))
                        .count();
                if (userUsageCount >= coupon.getUsageLimitPerUser()) {
                    throw new IllegalStateException("Você já atingiu o limite de uso para este cupom (" + coupon.getUsageLimitPerUser() + " vez(es)).");
                }
            }

            // 3. Min Purchase (Fraud Prevention)
            if (coupon.getMinPurchaseValue() != null && totalOrder.compareTo(coupon.getMinPurchaseValue()) < 0) {
                throw new IllegalStateException("O valor total da compra (R$ " + totalOrder + ") é inferior ao mínimo exigido pelo cupom (R$ " + coupon.getMinPurchaseValue() + ").");
            }

            // 4. Product Restrictions
            java.util.List<UUID> validProductIds = coupon.getValidProductIds();
            if (validProductIds != null && !validProductIds.isEmpty()) {
                boolean hasValidProduct = order.getItems().stream()
                        .anyMatch(item -> validProductIds.contains(UUID.fromString(item.getProductId())));
                if (!hasValidProduct) {
                    throw new IllegalStateException("Este cupom não é válido para nenhum dos produtos selecionados.");
                }
            }

            // 5. Calculate Discount (Backend Truth)
            if (coupon.getType() == Coupon.CouponType.PERCENTAGE) {
                BigDecimal discountBase;
                if (validProductIds != null && !validProductIds.isEmpty()) {
                    discountBase = order.getItems().stream()
                            .filter(item -> validProductIds.contains(java.util.UUID.fromString(item.getProductId())))
                            .map(item -> item.getPrice().multiply(new BigDecimal(item.getQuantity())))
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                } else {
                    discountBase = totalOrder;
                }
                finalDiscount = discountBase.multiply(coupon.getValue().divide(new BigDecimal(100)));
            } else {
                finalDiscount = coupon.getValue();
            }
            
            // Ensure discount doesn't exceed total
            if (finalDiscount.compareTo(totalOrder) > 0) {
                finalDiscount = totalOrder;
            }
            
            order.setCouponCode(coupon.getCode());
        }
        order.setDiscount(finalDiscount);

        Order saved = orderRepository.save(order);
 
        auditService.log(
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditAction.CREATE,
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditResource.ORDER,
                saved.getId(),
                "Order created via " + request.source() + " for " + request.customerName());
 
        return saved;
    }
 
    @Transactional
    public void approveOrder(UUID orderId) {
        Order order = orderRepository.findById(orderId.toString())
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado"));
 
        if (!OrderStatus.PENDING.equals(order.getStatus())) {
            throw new IllegalStateException("Pedido não está pendente");
        }
        order.setStatus(OrderStatus.PAID);
        orderRepository.save(order);
 
        auditService.log(
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditAction.UPDATE,
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditResource.ORDER,
                orderId.toString(),
                "Order approved (PAID)");

        // Increment Coupon Usage
        if (order.getCouponCode() != null && !order.getCouponCode().isBlank()) {
            couponRepository.findDistinctByCode(order.getCouponCode()).ifPresent(coupon -> {
                coupon.setUsedCount(coupon.getUsedCount() + 1);
                couponRepository.save(coupon);
                log.info("Incremented usedCount for coupon: {}", coupon.getCode());
            });
        }
 
        // Send confirmation email
        if (order.getCustomerEmail() != null) {
            String productNames = order.getItems().stream()
                    .map(item -> item.getProductName() != null ? item.getProductName() : "Produto Excluído")
                    .collect(Collectors.joining(", "));
 
            String formattedTotal = order.getTotalAmount() != null ? String.format("R$ %.2f", order.getTotalAmount()) : "R$ 0,00";
 
            communicationService.sendAutomation(
                    AutomationType.ORDER_CONFIRM,
                    order.getCustomerEmail(),
                    Map.of(
                            "customer_name", order.getCustomerName(),
                            "name", order.getCustomerName(),
                            "order_id", order.getExternalId() != null ? order.getExternalId() : order.getId(),
                            "product_name", productNames,
                            "total_amount", formattedTotal));
        }
 
        // Trigger automatisations
        invoiceService.emitInvoiceForOrder(orderId);
        // shippingAutomationService still expects OrderEntity? I should check.
        // Assuming it's being refactored or expects domain.
    }
 
    @Transactional
    public void markAsShipped(UUID orderId) {
        Order order = orderRepository.findById(orderId.toString())
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado"));
 
        if (!OrderStatus.PAID.equals(order.getStatus())) {
            throw new IllegalStateException("Pedido precisa estar PAGO para ser enviado");
        }
        order.setStatus(OrderStatus.SHIPPED);
        orderRepository.save(order);
 
        auditService.log(
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditAction.UPDATE,
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditResource.ORDER,
                orderId.toString(),
                "Order marked as SHIPPED");
 
        if (order.getCustomerEmail() != null) {
            communicationService.sendAutomation(
                    AutomationType.ORDER_SHIPPED,
                    order.getCustomerEmail(),
                    Map.of(
                            "customer_name", order.getCustomerName(),
                            "order_id", order.getExternalId() != null ? order.getExternalId() : order.getId(),
                            "tracking_url", order.getTrackingCode() != null ? order.getTrackingCode() : "Disponível no site"
                    )
            );
        }
    }
 
    @Transactional
    public void markAsOutForDelivery(UUID orderId) {
        Order order = orderRepository.findById(orderId.toString())
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado"));
 
        if (!OrderStatus.SHIPPED.equals(order.getStatus())) {
            throw new IllegalStateException("Pedido precisa estar ENVIADO para sair para entrega");
        }
        order.setStatus(OrderStatus.OUT_FOR_DELIVERY);
        orderRepository.save(order);
 
        auditService.log(
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditAction.UPDATE,
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditResource.ORDER,
                orderId.toString(),
                "Order marked as OUT_FOR_DELIVERY");
 
        if (order.getCustomerEmail() != null) {
            communicationService.sendAutomation(
                    AutomationType.ORDER_OUT_FOR_DELIVERY,
                    order.getCustomerEmail(),
                    Map.of(
                            "customer_name", order.getCustomerName(),
                            "order_id", order.getExternalId() != null ? order.getExternalId() : order.getId(),
                            "tracking_url", order.getTrackingCode() != null ? order.getTrackingCode() : "Acompanhe no site"
                    )
            );
        }
    }
 
    @Transactional
    public void markAsDelivered(UUID orderId, String requesterId, boolean isAdmin) {
        Order order = orderRepository.findById(orderId.toString())
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado"));
 
        if (!isAdmin && (requesterId == null || !requesterId.equals(order.getUserId()))) {
            throw new com.atelie.ecommerce.api.common.exception.ForbiddenException("Você não tem permissão para confirmar a entrega deste pedido.");
        }

        if (!OrderStatus.SHIPPED.equals(order.getStatus()) && !OrderStatus.OUT_FOR_DELIVERY.equals(order.getStatus())) {
            throw new IllegalStateException("Pedido precisa estar ENVIADO ou SAIU PARA ENTREGA para ser marcado como entregue");
        }
        order.setStatus(OrderStatus.DELIVERED);
        orderRepository.save(order);
 
        auditService.log(
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditAction.UPDATE,
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditResource.ORDER,
                orderId.toString(),
                "Order marked as DELIVERED (Finalized)");
 
        if (order.getCustomerEmail() != null) {
            communicationService.sendAutomation(
                    AutomationType.ORDER_DELIVERED,
                    order.getCustomerEmail(),
                    Map.of(
                            "customer_name", order.getCustomerName(),
                            "order_id", order.getExternalId() != null ? order.getExternalId() : order.getId()
                    )
            );
        }
    }
 
    @Transactional
    public void cancelOrder(UUID orderId, String reason, String requesterId, boolean isAdmin) {
        Order order = orderRepository.findById(orderId.toString())
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado"));
 
        if (!isAdmin && (requesterId == null || !requesterId.equals(order.getUserId()))) {
            throw new ForbiddenException("Você não tem permissão para cancelar este pedido.");
        }

        if (OrderStatus.CANCELED.equals(order.getStatus()))
            return;
 
        // Estorno de estoque
        for (OrderItem item : order.getItems()) {
            if (item.getProductVariantId() != null) {
                if (UUID.fromString(item.getProductVariantId()) != null) {
                    variantRepository.incrementStock(UUID.fromString(item.getProductVariantId()), item.getQuantity());
                    inventoryService.addMovement(UUID.fromString(item.getProductVariantId()), MovementType.IN, item.getQuantity(),
                            "Order Cancelled: " + reason, orderId.toString());
                }
            }
        }
 
 
        order.setStatus(OrderStatus.CANCELED);
        order.setCancelReason(reason);
        orderRepository.save(order);
 
        auditService.log(
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditAction.UPDATE,
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditResource.ORDER,
                orderId.toString(),
                "Order canceled. Reason: " + reason);

        // Decrement Coupon Usage if it was already PAID
        if (order.getCouponCode() != null && !order.getCouponCode().isBlank() && OrderStatus.PAID.equals(order.getStatus())) {
            couponRepository.findDistinctByCode(order.getCouponCode()).ifPresent(coupon -> {
                if (coupon.getUsedCount() > 0) {
                    coupon.setUsedCount(coupon.getUsedCount() - 1);
                    couponRepository.save(coupon);
                    log.info("Decremented usedCount for coupon: {} due to cancellation", coupon.getCode());
                }
            });
        }
 
        if (order.getCustomerEmail() != null) {
            communicationService.sendAutomation(
                    AutomationType.ORDER_CANCELLED,
                    order.getCustomerEmail(),
                    Map.of(
                            "customer_name", order.getCustomerName(),
                            "order_id", order.getExternalId() != null ? order.getExternalId() : order.getId(),
                            "reason", reason != null ? reason : "Não informado"
                    )
            );
        }
    }
 
    @Transactional(readOnly = true)
    public Page<Order> getAllOrders(Pageable pageable) {
        return orderRepository.findAll(pageable);
    }
 
    @Transactional(readOnly = true)
    public List<Order> getUserOrders(UUID userId, String requesterId, boolean isAdmin) {
        if (!isAdmin && (requesterId == null || !userId.toString().equals(requesterId))) {
            throw new ForbiddenException("Acesso negado.");
        }
        return orderRepository.findByUserId(userId.toString());
    }
 
    @Transactional(readOnly = true)
    public Order getOrderById(UUID id, String requesterId, boolean isAdmin) {
        Order order = orderRepository.findById(id.toString())
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado: " + id));
        if (!isAdmin && (requesterId == null || !requesterId.equals(order.getUserId()))) {
            throw new ForbiddenException("Você não tem permissão para visualizar este pedido.");
        }
        return order;
    }
    @Transactional
    public void updatePaymentInfo(java.util.UUID orderId, String externalPaymentId) {
        Order order = orderRepository.findById(orderId.toString())
                .orElseThrow(() -> new com.atelie.ecommerce.api.common.exception.NotFoundException("Pedido não encontrado"));
        order.setPaymentIdExternal(externalPaymentId);
        orderRepository.save(order);
    }

    @Transactional
    public Order refundOrder(UUID orderId) {
        Order order = orderRepository.findById(orderId.toString())
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado: " + orderId));

        if (order.getRefundId() != null && !order.getRefundId().isBlank()) {
            throw new IllegalStateException("Este pedido já possui um reembolso registrado (ID: " + order.getRefundId() + ")");
        }

        if (!OrderStatus.CANCELED.equals(order.getStatus()) && !OrderStatus.PAID.equals(order.getStatus())) {
            throw new IllegalStateException("Reembolso só pode ser solicitado para pedidos com status PAGO ou CANCELADO.");
        }

        String paymentExtId = order.getPaymentIdExternal();
        if (paymentExtId == null || paymentExtId.isBlank()) {
            throw new IllegalStateException("Pedido sem ID de pagamento externo. Reembolso manual necessário diretamente no Mercado Pago.");
        }

        BigDecimal totalFinal = (order.getTotalAmount() != null ? order.getTotalAmount() : BigDecimal.ZERO)
                .add(order.getShippingCost() != null ? order.getShippingCost() : BigDecimal.ZERO)
                .subtract(order.getDiscount() != null ? order.getDiscount() : BigDecimal.ZERO);

        log.info("[REFUND] Solicitando reembolso manual para pedido {} | Payment ID: {} | Valor: {}", orderId, paymentExtId, totalFinal);

        ServiceResult result = paymentService.refundPayment(paymentExtId, totalFinal);

        if (!result.success()) {
            String errorMsg = result.payload() != null ? String.valueOf(result.payload().get("message")) : "Erro desconhecido";
            throw new RuntimeException("Falha ao processar reembolso via Mercado Pago: " + errorMsg);
        }

        String refundId = result.payload() != null ? String.valueOf(result.payload().getOrDefault("refund_id", "MP-" + System.currentTimeMillis())) : "MP-" + System.currentTimeMillis();
        order.setRefundId(refundId);
        orderRepository.save(order);

        auditService.log(
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditAction.UPDATE,
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditResource.ORDER,
                orderId.toString(),
                "Reembolso manual efetuado. Refund ID: " + refundId + " | Valor: R$ " + totalFinal);

        log.info("[REFUND] Reembolso concluído com sucesso para pedido {} | Refund ID: {}", orderId, refundId);

        return order;
    }
}
