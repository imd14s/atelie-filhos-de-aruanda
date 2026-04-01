package com.atelie.ecommerce.application.service.order;
 
import com.atelie.ecommerce.api.common.exception.ForbiddenException;
import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.api.order.dto.CreateOrderItemRequest;
import com.atelie.ecommerce.api.order.dto.CreateOrderRequest;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.application.service.fiscal.InvoiceService;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.api.shipping.service.ShippingService;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.catalog.repository.ProductRepository;
import com.atelie.ecommerce.domain.catalog.repository.ProductVariantRepository;
import com.atelie.ecommerce.api.serviceengine.ServiceResult;
import com.atelie.ecommerce.domain.inventory.MovementType;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderItem;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.application.service.notification.StaffNotificationService;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.Authentication;
 
import java.util.UUID;
import java.util.Map;
import java.util.List;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;
 
@Service
@RequiredArgsConstructor
@Slf4j
@org.springframework.transaction.annotation.Transactional(readOnly = true)
public class OrderService {
 
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;
    private final InventoryService inventoryService;
    private final AuditService auditService;
    private final CommunicationService communicationService;
    private final InvoiceService invoiceService;
    private final ShippingAutomationService shippingAutomationService;
    private final PaymentService paymentService;
    private final CouponService couponService;
    private final ShippingService shippingService;
    private final StaffNotificationService staffNotificationService;
 
    @Transactional
    public Order processMarketplaceOrder(String source, String externalId, String customerName, String customerEmail, String customerPhone, List<CreateOrderItemRequest> items) {
        Optional<Order> existing = orderRepository.findByExternalIdAndSource(externalId, source);
        if (existing.isPresent()) {
            return existing.get();
        }
 
        Order order = Order.builder()
                .id(UUID.randomUUID().toString())
                .source(source)
                .externalId(externalId)
                .customerName(customerName)
                .customerEmail(customerEmail)
                .customerPhone(customerPhone)
                .status(OrderStatus.PENDING)
                .createdAt(OffsetDateTime.now())
                .updatedAt(OffsetDateTime.now())
                .items(new ArrayList<>())
                .build();
 
        for (CreateOrderItemRequest itemReq : items) {
            com.atelie.ecommerce.domain.catalog.model.Product product = productRepository.findById(itemReq.productId())
                    .orElseThrow(() -> new NotFoundException("Product not found: " + itemReq.productId()));
 
            final UUID finalVariantId;
            com.atelie.ecommerce.domain.catalog.model.ProductVariant variant;
 
            if (itemReq.variantId() != null) {
                finalVariantId = itemReq.variantId();
                variant = variantRepository.findById(finalVariantId)
                        .orElseThrow(() -> new NotFoundException("Variant not found: " + finalVariantId));
            } else {
                var variants = variantRepository.findByProductId(product.getId());
                if (!variants.isEmpty()) {
                    variant = variants.get(0);
                    finalVariantId = variant.getId();
                } else {
                    variant = null;
                    finalVariantId = null;
                }
            }
 
            if (variant != null) {
                variantRepository.findById(finalVariantId).ifPresent(v -> {
                    v.setStockQuantity(v.getStockQuantity() - itemReq.quantity());
                    variantRepository.save(v);
                });
                
                inventoryService.addMovement(
                        finalVariantId,
                        MovementType.OUT,
                        itemReq.quantity(),
                        "Order Created: " + order.getId(),
                        order.getId());
            }
 
            BigDecimal itemPrice = (variant != null && variant.getPrice() != null) ? variant.getPrice() : product.getPrice();
 
            order.getItems().add(OrderItem.builder()
                    .id(UUID.randomUUID().toString())
                    .productId(product.getId().toString())
                    .productVariantId(finalVariantId != null ? finalVariantId.toString() : null)
                    .productName(product.getName())
                    .sku(variant != null ? variant.getSku() : null)
                    .productImage(variant != null ? variant.getImageUrl() : product.getImageUrl())
                    .quantity(itemReq.quantity())
                    .price(itemPrice)
                    .discount(BigDecimal.ZERO)
                    .build());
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
        String userId = null;
        if (request.userId() != null) {
            final String requestUserId = request.userId().toString();
            userId = requestUserId;
            
            // ZERO TRUST: Validar se o userId do request pertence ao usuário autenticado
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && !auth.getPrincipal().equals("anonymousUser")) {
                final String authenticatedEmail = auth.getName();
                
                // Buscar o usuário autênticado para conferir o ID
                userRepository.findByEmail(authenticatedEmail).ifPresent(authUser -> {
                    if (!authUser.getId().toString().equals(requestUserId)) {
                        log.warn("[SECURITY-ALERT] Usuário {} tentou criar pedido para outro userId: {}", authenticatedEmail, requestUserId);
                        throw new ForbiddenException("Você não tem permissão para criar pedidos para outro usuário.");
                    }
                });
            }
        }
        
        Order order = Order.builder()
                .id(UUID.randomUUID().toString())
                .userId(userId)
                .source(request.source())
                .externalId(request.externalId() != null ? request.externalId() : UUID.randomUUID().toString())
                .customerName(request.customerName())
                .customerEmail(request.customerEmail())
                .status(OrderStatus.PENDING)
                .createdAt(OffsetDateTime.now())
                .updatedAt(OffsetDateTime.now())
                .utmSource(request.utmSource())
                .utmMedium(request.utmMedium())
                .utmCampaign(request.utmCampaign())
                .shippingStreet(request.shippingStreet())
                .shippingNumber(request.shippingNumber())
                .shippingComplement(request.shippingComplement())
                .shippingNeighborhood(request.shippingNeighborhood())
                .shippingCity(request.shippingCity())
                .shippingState(request.shippingState())
                .shippingZipCode(request.shippingZipCode())
                // .shippingCost(request.shippingCost()) // Ignorado: será recalculado abaixo
                .shippingProvider(request.shippingProvider())
                .shippingServiceId(request.shippingServiceId())
                .customerDocument(request.customerDocument())
                .customerPhone(request.customerPhone())
                .installments(request.installments())
                .paymentMethod(request.paymentMethod())
                .items(new ArrayList<>())
                .build();
 
        BigDecimal totalOrder = BigDecimal.ZERO;
 
        for (CreateOrderItemRequest itemReq : request.items()) {
            com.atelie.ecommerce.domain.catalog.model.Product product = productRepository.findById(itemReq.productId())
                    .orElseThrow(() -> new NotFoundException("Product not found: " + itemReq.productId()));
 
            if (Boolean.FALSE.equals(product.getActive())) {
                throw new IllegalStateException("O produto '" + product.getName() + "' não está mais disponível.");
            }
 
            final UUID finalTVariantId;
            com.atelie.ecommerce.domain.catalog.model.ProductVariant variant;
 
            if (itemReq.variantId() != null) {
                finalTVariantId = itemReq.variantId();
                variant = variantRepository.findById(finalTVariantId)
                        .orElseThrow(() -> new NotFoundException("Variante não encontrada: " + finalTVariantId));
            } else {
                var variants = variantRepository.findByProductId(product.getId());
                if (!variants.isEmpty()) {
                    variant = variants.get(0);
                    finalTVariantId = variant.getId();
                } else {
                    throw new IllegalStateException("Produto sem variantes cadastradas.");
                }
            }
 
            if (variant.getStockQuantity() < itemReq.quantity()) {
                throw new IllegalStateException("Estoque insuficiente para '" + product.getName() + "'.");
            }
            variant.setStockQuantity(variant.getStockQuantity() - itemReq.quantity());
            variantRepository.save(variant);
 
            inventoryService.addMovement(finalTVariantId, MovementType.OUT, itemReq.quantity(), "Sale Order " + order.getId(), order.getId());
 
            BigDecimal finalPrice = (variant.getPrice() != null) ? variant.getPrice() : product.getPrice();
            BigDecimal itemTotal = finalPrice.multiply(new BigDecimal(itemReq.quantity()));
            totalOrder = totalOrder.add(itemTotal);
 
            order.getItems().add(OrderItem.builder()
                    .id(UUID.randomUUID().toString())
                    .productId(product.getId().toString())
                    .productVariantId(finalTVariantId != null ? finalTVariantId.toString() : null)
                    .productName(product.getName())
                    .sku(variant != null ? variant.getSku() : null)
                    .productImage(variant != null ? variant.getImageUrl() : product.getImageUrl())
                    .quantity(itemReq.quantity())
                    .price(finalPrice)
                    .discount(BigDecimal.ZERO)
                    .build());
        }
 
        order.setTotalAmount(totalOrder);
 
        // 1. RE-CÁLCULO DE FRETE (Zero Trust)
        BigDecimal recalculatedShippingCost = BigDecimal.ZERO;
        if (request.shippingZipCode() != null && !request.shippingZipCode().isBlank()) {
            try {
                var shippingItems = request.items().stream()
                        .map(i -> {
                            var item = new com.atelie.ecommerce.api.shipping.dto.ShippingQuoteRequest.ShippingItem();
                            item.setProductId(i.productId());
                            item.setQuantity(i.quantity());
                            return item;
                        }).collect(Collectors.toList());

                var quoteResponse = shippingService.quote(request.shippingZipCode(), totalOrder, request.shippingProvider(), shippingItems);
                
                if (quoteResponse != null && quoteResponse.getOptions() != null) {
                    // Tenta encontrar o serviço exato pelo ID ou Provider
                    recalculatedShippingCost = quoteResponse.getOptions().stream()
                            .filter(opt -> {
                                String optId = (String) opt.get("id");
                                return optId != null && optId.equals(request.shippingServiceId());
                            })
                            .map(opt -> new BigDecimal(opt.get("price").toString()))
                            .findFirst()
                            .orElse(quoteResponse.getShippingCost() != null ? quoteResponse.getShippingCost() : BigDecimal.ZERO);
                }
            } catch (Exception e) {
                log.error("Erro ao re-calcular frete para pedido. Usando valor do request como fallback (PERIGO), ou zero.", e);
                recalculatedShippingCost = request.shippingCost() != null ? request.shippingCost() : BigDecimal.ZERO;
            }
        }
        order.setShippingCost(recalculatedShippingCost);

        // 2. RE-CÁLCULO DE DESCONTO (Zero Trust)
        BigDecimal finalDiscount = BigDecimal.ZERO;
        
        // Desconto por Cupom
        if (request.couponCode() != null && !request.couponCode().isBlank()) {
            Map<String, Object> validation = couponService.validate(
                    request.couponCode(),
                    request.userId(),
                    totalOrder,
                    order.getItems().stream().map(OrderItem::getProductId).collect(Collectors.toList())
            );

            if (Boolean.TRUE.equals(validation.get("valid"))) {
                Coupon coupon = (Coupon) validation.get("coupon");
                if (coupon.getType() == Coupon.CouponType.PERCENTAGE) {
                    finalDiscount = totalOrder.multiply(coupon.getValue().divide(new BigDecimal("100"), 2, java.math.RoundingMode.HALF_UP));
                } else {
                    finalDiscount = coupon.getValue();
                }
            }
        }

        // Desconto de PIX (5% fixo se não houver cupom)
        if (finalDiscount.compareTo(BigDecimal.ZERO) == 0 && "pix".equalsIgnoreCase(request.paymentMethod())) {
            finalDiscount = totalOrder.multiply(new BigDecimal("0.05")).setScale(2, java.math.RoundingMode.HALF_UP);
            log.info("Aplicando desconto automático de 5% para pagamento PIX.");
        }

        BigDecimal maxDiscount = totalOrder.multiply(new BigDecimal("0.50")).setScale(2, java.math.RoundingMode.HALF_UP);
        if (finalDiscount.compareTo(maxDiscount) > 0) {
            log.warn("Desconto de R$ {} excede o limite de 50% do pedido. Limitando a R$ {}", finalDiscount, maxDiscount);
            finalDiscount = maxDiscount;
        }

        order.setDiscount(finalDiscount);
        order.setCouponCode(request.couponCode());
 
        Order saved = orderRepository.save(order);

        // Notificação Staff
        staffNotificationService.notifyStaff(
            StaffNotificationType.ORDER_PLACED,
            Map.of(
                "order_id", saved.getExternalId() != null ? saved.getExternalId() : saved.getId(),
                "customer_name", saved.getCustomerName(),
                "total_amount", String.format("R$ %.2f", saved.getTotalAmount().add(saved.getShippingCost()).subtract(saved.getDiscount()))
            )
        );

        auditService.log(
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditAction.CREATE,
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditResource.ORDER,
                saved.getId(),
                "Order created for customer " + order.getCustomerName());
 
        return saved;
    }
 
    @Transactional
    public void approveOrder(UUID orderId) {
        Order order = orderRepository.findById(orderId.toString())
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado"));
 
        if (order.getStatus() == OrderStatus.PAID) return;
 
        order.setStatus(OrderStatus.PAID);
        orderRepository.save(order);
 
        if (order.getCouponCode() != null && !order.getCouponCode().isBlank()) {
            couponService.incrementUsage(order.getCouponCode());
        }
 
        auditService.log(
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditAction.UPDATE,
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditResource.ORDER,
                order.getId(),
                "Order marked as PAID (Approved)");
 
        if (order.getCustomerEmail() != null) {
            String productNames = order.getItems().stream()
                    .map(item -> item.getProductName() != null ? item.getProductName() : "Produto")
                    .collect(Collectors.joining(", "));
 
            communicationService.sendAutomation(
                    AutomationType.ORDER_PAYMENT_CONFIRMED,
                    order.getCustomerEmail(),
                    Map.of(
                            "customer_name", order.getCustomerName(),
                            "order_id", order.getExternalId() != null ? order.getExternalId() : order.getId(),
                            "product_name", productNames,
                            "total_amount", order.getTotalAmount() != null ? String.format("R$ %.2f", order.getTotalAmount()) : "R$ 0,00"));
        }
 
        invoiceService.emitInvoiceForOrder(UUID.fromString(order.getId()));
        shippingAutomationService.automateShipping(order);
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
                order.getId(),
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
                order.getId(),
                "Order marked as OUT_FOR_DELIVERY");
 
        if (order.getCustomerEmail() != null) {
            communicationService.sendAutomation(
                    AutomationType.ORDER_OUT_FOR_DELIVERY,
                    order.getCustomerEmail(),
                    Map.of(
                            "customer_name", order.getCustomerName(),
                            "order_id", order.getExternalId() != null ? order.getExternalId() : order.getId()
                    )
            );
        }
    }
 
    @Transactional
    public void markAsDelivered(UUID orderId, String requesterId, boolean isAdmin) {
        Order order = orderRepository.findById(orderId.toString())
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado"));
 
        if (!isAdmin && (requesterId == null || !requesterId.equals(order.getUserId()))) {
            throw new ForbiddenException("Você não tem permissão.");
        }
 
        order.setStatus(OrderStatus.DELIVERED);
        orderRepository.save(order);
 
        auditService.log(
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditAction.UPDATE,
                com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditResource.ORDER,
                order.getId(),
                "Order marked as DELIVERED");
    }
 
    @Transactional
    public void cancelOrder(UUID orderId, String reason, String requesterId, boolean isAdmin) {
        Order order = orderRepository.findById(orderId.toString())
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado"));
 
        if (!isAdmin && (requesterId == null || !requesterId.equals(order.getUserId()))) {
            throw new ForbiddenException("Você não tem permissão.");
        }
        if (order.getStatus() == OrderStatus.PAID) {
            this.refundOrder(orderId);
        }
 
        for (OrderItem item : order.getItems()) {
            if (item.getProductVariantId() != null) {
                variantRepository.findById(UUID.fromString(item.getProductVariantId())).ifPresent(v -> {
                    v.setStockQuantity(v.getStockQuantity() + item.getQuantity());
                    variantRepository.save(v);
                });
            }
        }
 
        order.setStatus(OrderStatus.CANCELED);
        order.setCancelReason(reason);
        orderRepository.save(order);

        // Notificação Staff
        staffNotificationService.notifyStaff(
            StaffNotificationType.ORDER_CANCELLED,
            Map.of(
                "order_id", order.getExternalId() != null ? order.getExternalId() : order.getId(),
                "customer_name", order.getCustomerName(),
                "reason", reason != null ? reason : "Não especificado"
            )
        );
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
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado"));
        if (!isAdmin && (requesterId == null || !requesterId.equals(order.getUserId()))) {
            throw new ForbiddenException("Acesso negado.");
        }
        return order;
    }
 
    @Transactional
    public void updatePaymentInfo(UUID orderId, String externalPaymentId) {
        Order order = orderRepository.findById(orderId.toString())
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado"));
        order.setPaymentIdExternal(externalPaymentId);
        orderRepository.save(order);
    }
 
    @Transactional
    public Order refundOrder(UUID orderId) {
        Order order = orderRepository.findById(orderId.toString())
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado"));
 
        String paymentIdExternal = order.getPaymentIdExternal();
 
        if (paymentIdExternal == null || paymentIdExternal.isBlank()) {
            log.info("Tentando recuperar paymentIdExternal para o pedido {}...", orderId);
            ServiceResult searchResult = paymentService.searchPaymentByReference(orderId.toString());
            if (searchResult.success() && Boolean.TRUE.equals(searchResult.payload().get("found"))) {
                paymentIdExternal = String.valueOf(searchResult.payload().get("external_id"));
                order.setPaymentIdExternal(paymentIdExternal);
                orderRepository.save(order);
                log.info("paymentIdExternal recuperado com sucesso: {}", paymentIdExternal);
            } else {
                log.error("Não foi possível recuperar o paymentIdExternal para o pedido {}. Estorno não pode ser processado automaticamente.", orderId);
                throw new RuntimeException("Não foi possível localizar o pagamento no Mercado Pago. O estorno automático requer o ID do pagamento.");
            }
        }
 
        ServiceResult result = paymentService.refundPayment(paymentIdExternal, order.getTotalAmount());
        if (!result.success()) {
            String errorMessage = result.payload() != null ? String.valueOf(result.payload().getOrDefault("message", "Erro desconhecido")) : "Erro desconhecido";
            
            if (errorMessage.contains("not valid for the current payment state") || errorMessage.contains("2063")) {
                log.warn("Mercado Pago informou que o pagamento já não permite estorno (provavelmente já estornado). Sincronizando estado local para pedido {}.", orderId);
                order.setStatus(OrderStatus.CANCELED);
                order.setRefundId("ALREADY_REFUNDED_EXTERNAL");
                return orderRepository.save(order);
            }
            
            throw new RuntimeException("Falha no estorno: " + errorMessage);
        }
 
        String refundId = String.valueOf(result.payload().getOrDefault("refund_id", UUID.randomUUID().toString()));
        order.setRefundId(refundId);
        order.setStatus(OrderStatus.CANCELED);
        return orderRepository.save(order);
    }
 
    @Transactional
    public void generateShippingLabel(UUID orderId) {
        Order order = orderRepository.findById(orderId.toString())
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado"));
        
        if (!"Melhor Envio".equalsIgnoreCase(order.getShippingProvider())) {
            throw new IllegalStateException("Pedido não utiliza Melhor Envio");
        }
        
        shippingAutomationService.automateShipping(order);
    }
}
