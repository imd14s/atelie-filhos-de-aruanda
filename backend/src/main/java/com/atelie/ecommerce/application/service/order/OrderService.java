package com.atelie.ecommerce.application.service.order;

import com.atelie.ecommerce.domain.exception.ForbiddenException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.exception.PaymentProcessingException;
import com.atelie.ecommerce.domain.order.dto.CreateOrderRequest;
import com.atelie.ecommerce.application.dto.shipping.ShippingOptionResponse;
import com.atelie.ecommerce.domain.shipping.model.ShippingOptionVO;
import com.atelie.ecommerce.application.service.shipping.ShippingService;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.application.service.fiscal.InvoiceService;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.application.service.notification.StaffNotificationService;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.catalog.repository.ProductRepository;
import com.atelie.ecommerce.domain.catalog.repository.ProductVariantRepository;
import com.atelie.ecommerce.domain.inventory.MovementType;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationType;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderItem;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.domain.payment.model.TransactionResult;
import com.atelie.ecommerce.application.service.affiliate.AffiliateCommissionService;
import com.atelie.ecommerce.application.service.affiliate.AffiliateService;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateCouponRepository;
import com.atelie.ecommerce.domain.affiliate.model.Affiliate;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateStatus;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateCoupon;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateCommission;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.Optional;
import java.util.HashSet;
import com.atelie.ecommerce.domain.common.validation.SecurityValidator;
 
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
    private final StaffNotificationService staffNotificationService;
    private final ShippingService shippingService;
    private final SecurityValidator securityValidator;
    
    private final AffiliateCommissionService commissionService;
    private final AffiliateCouponRepository affiliateCouponRepository;
    private final AffiliateService affiliateService;

    public BigDecimal sumTotalSales() {
        return orderRepository.sumTotalSales();
    }

    public long countPendingOrders() {
        return orderRepository.countPendingOrders();
    }

    public List<Order> findAll() {
        return orderRepository.findAll();
    }
 
    @Transactional
    public Order createOrder(CreateOrderRequest request, UserPrincipal principal) {
        // Validações de Segurança (Hardening)
        securityValidator.validateField("Customer Name", request.customerName(), true, true, false);
        securityValidator.validateField("Customer Email", request.customerEmail(), false, true, false);
        securityValidator.validateField("Shipping Street", request.shippingStreet(), true, true, false);
        securityValidator.validateField("Shipping Neighborhood", request.shippingNeighborhood(), true, true, false);
        securityValidator.validateField("Shipping City", request.shippingCity(), true, true, false);

        String userId = (principal != null) ? principal.getId() : (request.userId() != null ? request.userId().toString() : null);
        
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

        for (CreateOrderRequest.OrderItem itemReq : request.items()) {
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

            if (itemReq.quantity() <= 0) {
                throw new IllegalArgumentException("Quantidade deve ser positiva.");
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
                        .map(i -> (Object) i)
                        .collect(java.util.stream.Collectors.toList());
  
                var quoteResponse = shippingService.quote(request.shippingZipCode(), totalOrder, request.shippingProvider(), shippingItems);
                
                if (quoteResponse != null && quoteResponse.options() != null && !quoteResponse.options().isEmpty()) {
                    recalculatedShippingCost = quoteResponse.options().stream()
                            .filter(opt -> {
                                String optId = opt.id();
                                return optId != null && optId.equals(request.shippingServiceId());
                            })
                            .map(ShippingOptionVO::price)
                            .findFirst()
                            .orElse(quoteResponse.shippingCost() != null ? quoteResponse.shippingCost() : BigDecimal.ZERO);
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
            CouponValidationResult validation = couponService.validate(
                    request.couponCode(),
                    request.userId(),
                    totalOrder,
                    order.getItems().stream().map(OrderItem::getProductId).collect(Collectors.toList())
            );
 
            if (validation.valid()) {
                finalDiscount = validation.discountAmount();
                log.info("Cupom {} aplicado com sucesso. Desconto: {}", request.couponCode(), finalDiscount);
            } else {
                log.warn("Tentativa de uso de cupom inválido: {}. Motivo: {}", request.couponCode(), validation.message());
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
        String orderIdStr = saved.getExternalId() != null ? saved.getExternalId() : saved.getId();
        var emailContext = com.atelie.ecommerce.domain.marketing.dto.EmailContext.forStaffAlert(
            orderIdStr,
            saved.getCustomerName(),
            saved.getTotalAmount().add(saved.getShippingCost()).subtract(saved.getDiscount()),
            null
        );
        staffNotificationService.notifyStaff(StaffNotificationType.ORDER_PLACED, emailContext);
 
        auditService.log(
                com.atelie.ecommerce.domain.audit.model.AuditAction.CREATE,
                com.atelie.ecommerce.domain.audit.model.AuditResource.ORDER,
                saved.getId(),
                "Order created for customer " + order.getCustomerName(),
                principal);
  
        return saved;
    }
 
    @Transactional
    public void processPaymentNotification(UUID orderId, BigDecimal paidAmount, String status, String externalPaymentId) {
        Order order = orderRepository.findById(orderId.toString())
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado"));

        if ("approved".equalsIgnoreCase(status)) {
            BigDecimal expectedAmount = order.getFinalTotal();
            BigDecimal diff = expectedAmount.subtract(paidAmount != null ? paidAmount : BigDecimal.ZERO).abs();

            if (paidAmount == null || (paidAmount.compareTo(expectedAmount) < 0 && diff.compareTo(new BigDecimal("0.02")) > 0)) {
                log.error("Tentativa de aprovação com valor insuficiente. Pedido: {}, Esperado: {}, Pago: {}", orderId, expectedAmount, paidAmount);
                throw new java.lang.SecurityException("Valor pago insuficiente para o pedido " + orderId);
            }

            UserPrincipal systemPrincipal = UserPrincipal.create(
                    "SYSTEM", "Order System", "system@atelie.com", null,
                    List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_ADMIN")),
                    false
            );
            this.updatePaymentInfo(orderId, externalPaymentId);
            this.approveOrder(orderId, systemPrincipal);
        } else if ("rejected".equalsIgnoreCase(status) || "cancelled".equalsIgnoreCase(status)) {
            UserPrincipal systemPrincipal = UserPrincipal.create(
                    "SYSTEM", "Order System", "system@atelie.com", null,
                    List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_ADMIN")),
                    false
            );
            this.cancelOrder(orderId, "Pagamento " + status, systemPrincipal);
        }
    }

    @Transactional
    public void approveOrder(UUID orderId, UserPrincipal principal) {
        Order order = orderRepository.findById(orderId.toString())
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado"));
  
        if (order.getStatus() == OrderStatus.PAID) return;
  
        order.setStatus(OrderStatus.PAID);
        orderRepository.save(order);
  
        if (order.getCouponCode() != null && !order.getCouponCode().isBlank()) {
            UUID userId = order.getUserId() != null ? UUID.fromString(order.getUserId()) : null;
            couponService.incrementUsage(order.getCouponCode(), userId);
            
            // Integrar comissão do criador
            try {
                handleAffiliateCommission(order);
            } catch (Exception e) {
                log.error("Erro ao processar comissão do criador para o pedido {}", order.getId(), e);
            }
        }
  
        auditService.log(
                com.atelie.ecommerce.domain.audit.model.AuditAction.UPDATE,
                com.atelie.ecommerce.domain.audit.model.AuditResource.ORDER,
                order.getId(),
                "Order marked as PAID (Approved)",
                principal);
  
        if (order.getCustomerEmail() != null) {
            String productNames = order.getItems() != null ? order.getItems().stream()
                    .map(item -> item.getProductName() != null ? item.getProductName() : "Produto")
                    .collect(Collectors.joining(", ")) : "Pedido";
   
            var emailContext = com.atelie.ecommerce.domain.marketing.dto.EmailContext.forOrderConfirmation(
                order.getExternalId() != null ? order.getExternalId() : order.getId(),
                order.getCustomerName(),
                productNames,
                order.getTotalAmount());
            communicationService.sendAutomation(
                    AutomationType.ORDER_PAYMENT_CONFIRMED,
                    order.getCustomerEmail(),
                    emailContext);
        }
  
        invoiceService.emitInvoiceForOrder(UUID.fromString(order.getId()));
        shippingAutomationService.automateShipping(order);
    }

    private void handleAffiliateCommission(Order order) {
        couponService.findByCode(order.getCouponCode()).ifPresent(coupon -> {
            affiliateCouponRepository.findByCouponId(coupon.getId()).ifPresent(affiliateCoupon -> {
                try {
                    Affiliate affiliate = affiliateService.findById(affiliateCoupon.getAffiliateId());
                    if (AffiliateStatus.APPROVED.equals(affiliate.getStatus())) {
                        BigDecimal shipping = order.getShippingCost() != null ? order.getShippingCost() : BigDecimal.ZERO;
                        BigDecimal productSubtotal = order.getTotalAmount().subtract(shipping);
                        
                        BigDecimal commissionValue = AffiliateCommission.calculateCommission(
                            productSubtotal, 
                            affiliate.getCommissionRate()
                        );
                        
                        commissionService.recordCommission(
                            affiliate.getId(),
                            UUID.fromString(order.getId()),
                            commissionValue
                        );
                        log.info("Comissão de R$ {} registrada para o criador {} pelo pedido {}", 
                            commissionValue, affiliate.getId(), order.getId());
                    }
                } catch (Exception e) {
                    log.error("Falha ao registrar comissão para o criador no pedido {}", order.getId(), e);
                }
            });
        });
    }
 
    @Transactional
    public void markAsShipped(UUID orderId, UserPrincipal principal) {
        Order order = orderRepository.findById(orderId.toString())
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado"));
  
        if (!OrderStatus.PAID.equals(order.getStatus())) {
            throw new IllegalStateException("Pedido precisa estar PAGO para ser enviado");
        }
        order.setStatus(OrderStatus.SHIPPED);
        orderRepository.save(order);
  
        auditService.log(
                com.atelie.ecommerce.domain.audit.model.AuditAction.UPDATE,
                com.atelie.ecommerce.domain.audit.model.AuditResource.ORDER,
                order.getId(),
                "Order marked as SHIPPED",
                principal);
  
        if (order.getCustomerEmail() != null) {
            var emailContext = com.atelie.ecommerce.domain.marketing.dto.EmailContext.forOrderShipped(
                order.getExternalId() != null ? order.getExternalId() : order.getId(),
                order.getCustomerName(),
                order.getTrackingCode() != null ? order.getTrackingCode() : "Disponível no site"
            );
            communicationService.sendAutomation(
                    AutomationType.ORDER_SHIPPED,
                    order.getCustomerEmail(),
                    emailContext
            );
        }
    }
 
    @Transactional
    public void markAsOutForDelivery(UUID orderId, UserPrincipal principal) {
        Order order = orderRepository.findById(orderId.toString())
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado"));
  
        if (!OrderStatus.SHIPPED.equals(order.getStatus())) {
            throw new IllegalStateException("Pedido precisa estar ENVIADO para sair para entrega");
        }
        order.setStatus(OrderStatus.OUT_FOR_DELIVERY);
        orderRepository.save(order);
  
        auditService.log(
                com.atelie.ecommerce.domain.audit.model.AuditAction.UPDATE,
                com.atelie.ecommerce.domain.audit.model.AuditResource.ORDER,
                order.getId(),
                "Order marked as OUT_FOR_DELIVERY",
                principal);
  
        if (order.getCustomerEmail() != null) {
            var emailContext = com.atelie.ecommerce.domain.marketing.dto.EmailContext.forOrderShipped(
                order.getExternalId() != null ? order.getExternalId() : order.getId(),
                order.getCustomerName(),
                null
            );
            communicationService.sendAutomation(
                    AutomationType.ORDER_OUT_FOR_DELIVERY,
                    order.getCustomerEmail(),
                    emailContext
            );
        }
    }
 
    @Transactional
    public void markAsDelivered(UUID orderId, UserPrincipal principal) {
        Order order = orderRepository.findById(orderId.toString())
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado"));
  
        if (principal == null || (!principal.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")) 
                && !principal.getId().equals(order.getUserId()))) {
            throw new ForbiddenException("Você não tem permissão.");
        }
  
        order.setStatus(OrderStatus.DELIVERED);
        orderRepository.save(order);
  
        auditService.log(
                com.atelie.ecommerce.domain.audit.model.AuditAction.UPDATE,
                com.atelie.ecommerce.domain.audit.model.AuditResource.ORDER,
                order.getId(),
                "Order marked as DELIVERED",
                principal);
    }
 
    @Transactional
    public void cancelOrder(UUID orderId, String reason, UserPrincipal principal) {
        Order order = orderRepository.findById(orderId.toString())
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado"));
  
        if (principal == null || (!principal.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")) 
                && !principal.getId().equals(order.getUserId()))) {
            throw new ForbiddenException("Você não tem permissão.");
        }

        if (order.getStatus() == OrderStatus.PAID) {
            this.refundOrder(orderId, principal);
        }
  
for (OrderItem item : order.getItems()) {
			if (item.getProductVariantId() != null) {
				variantRepository.findById(UUID.fromString(item.getProductVariantId())).ifPresent(v -> {
					v.setStockQuantity(v.getStockQuantity() + item.getQuantity());
					variantRepository.save(v);
					
					inventoryService.addMovement(
						UUID.fromString(item.getProductVariantId()),
						com.atelie.ecommerce.domain.inventory.MovementType.IN,
						item.getQuantity(),
						"Cancelamento do pedido " + order.getId(),
						order.getId()
					);
				});
			}
		}
  
        order.setStatus(OrderStatus.CANCELED);
        order.setCancelReason(reason);
        orderRepository.save(order);
 
        // Notificação Staff
        String orderIdStr = order.getExternalId() != null ? order.getExternalId() : order.getId();
        var emailContext = com.atelie.ecommerce.domain.marketing.dto.EmailContext.forStaffAlert(
            orderIdStr,
            order.getCustomerName(),
            null,
            reason != null ? reason : "Não especificado"
        );
        staffNotificationService.notifyStaff(StaffNotificationType.ORDER_CANCELLED, emailContext);
    }
 
    @Transactional(readOnly = true)
    public Page<Order> getAllOrders(Pageable pageable) {
        return orderRepository.findAll(pageable);
    }
 
    @Transactional(readOnly = true)
    public Page<Order> getUserOrders(UUID userId, Pageable pageable, UserPrincipal principal) {
        if (principal == null || (!principal.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")) 
                && !principal.getId().equals(userId.toString()))) {
            throw new ForbiddenException("Você não tem permissão.");
        }
        return orderRepository.findByUserId(userId.toString(), pageable);
    }
 
    @Transactional(readOnly = true)
    public Order getOrderById(UUID id, UserPrincipal principal) {
        Order order = orderRepository.findById(id.toString())
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado"));
        
        if (principal == null || (!principal.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")) 
                && !principal.getId().equals(order.getUserId()))) {
            throw new ForbiddenException("Você não tem permissão.");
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
    public Order refundOrder(UUID orderId, UserPrincipal principal) {
        Order order = orderRepository.findById(orderId.toString())
                .orElseThrow(() -> new NotFoundException("Pedido não encontrado"));
  
        String paymentIdExternal = order.getPaymentIdExternal();
  
        if (paymentIdExternal == null || paymentIdExternal.isBlank()) {
            log.info("Tentando recuperar paymentIdExternal para o pedido {}...", orderId);
            TransactionResult searchResult = paymentService.searchPaymentByReference(orderId.toString());
            if (!searchResult.isError() && Boolean.TRUE.equals(searchResult.getRawPayload().get("found"))) {
                paymentIdExternal = String.valueOf(searchResult.getRawPayload().get("external_id"));
                order.setPaymentIdExternal(paymentIdExternal);
                orderRepository.save(order);
                log.info("paymentIdExternal recuperado com sucesso: {}", paymentIdExternal);
            } else {
                log.error("Não foi possível recuperar o paymentIdExternal para o pedido {}. Estorno não pode ser processado automaticamente.", orderId);
                throw new PaymentProcessingException("Não foi possível localizar o pagamento no Mercado Pago. O estorno automático requer o ID do pagamento.");
            }
        }
  
        TransactionResult result = paymentService.refundPayment(paymentIdExternal, order.getTotalAmount());
        if (result.isError()) {
            String errorMessage = result.getErrorMessage() != null ? result.getErrorMessage() : "Erro desconhecido";
            
            if (errorMessage.contains("not valid for the current payment state") || errorMessage.contains("2063")) {
                log.warn("Mercado Pago informou que o pagamento já não permite estorno (provavelmente já estornado). Sincronizando estado local para pedido {}.", orderId);
                order.setStatus(OrderStatus.CANCELED);
                order.setRefundId("ALREADY_REFUNDED_EXTERNAL");
                return orderRepository.save(order);
            }
            
            throw new PaymentProcessingException("Falha ao processar estorno: " + errorMessage);
        }
  
        String refundId = String.valueOf(result.getRawPayload().getOrDefault("refund_id", UUID.randomUUID().toString()));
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
