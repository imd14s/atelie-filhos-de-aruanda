package com.atelie.ecommerce.application.service.order;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.affiliate.AffiliateCommissionService;
import com.atelie.ecommerce.application.service.affiliate.AffiliateCouponService;
import com.atelie.ecommerce.application.service.affiliate.AffiliateService;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.application.service.fiscal.InvoiceService;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.application.service.marketing.EmailTemplateRenderer;
import com.atelie.ecommerce.application.service.notification.StaffNotificationService;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.application.service.shipping.ShippingService;
import com.atelie.ecommerce.domain.affiliate.model.Affiliate;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateCommission;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateStatus;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.catalog.repository.ProductRepository;
import com.atelie.ecommerce.domain.catalog.repository.ProductVariantRepository;
import com.atelie.ecommerce.domain.common.validation.SecurityValidator;
import com.atelie.ecommerce.domain.exception.ForbiddenException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.exception.PaymentProcessingException;
import com.atelie.ecommerce.domain.inventory.MovementType;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.CouponDiscountPolicy;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationType;
import com.atelie.ecommerce.domain.order.dto.CreateOrderRequest;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderItem;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.domain.payment.model.TransactionResult;
import com.atelie.ecommerce.domain.shipping.gateway.ShippingQuoteCache;
import com.atelie.ecommerce.infrastructure.persistence.order.OrderStatusHistoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.order.OrderStatusHistoryRepository;

@Service
@org.springframework.transaction.annotation.Transactional(readOnly = true)
public class OrderService {

	private static final Logger log = LoggerFactory.getLogger(OrderService.class);

	private final OrderRepository orderRepository;
	private final UserRepository userRepository;
	private final ProductRepository productRepository;
	private final ProductVariantRepository variantRepository;
	private final InventoryService inventoryService;
	private final AuditService auditService;
	private final CommunicationService communicationService;

	@org.springframework.beans.factory.annotation.Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.AlertDeduplicationService alertDeduplicationService;
	private final InvoiceService invoiceService;
	private final ShippingAutomationService shippingAutomationService;
	private final PaymentService paymentService;
	private final CouponService couponService;
	private final StaffNotificationService staffNotificationService;
	private final ShippingService shippingService;
	private final SecurityValidator securityValidator;
	private final ShippingQuoteCache shippingQuoteCache;
	private final OrderStatusHistoryRepository orderStatusHistoryRepository;

private final AffiliateCommissionService commissionService;
private final AffiliateCouponService affiliateCouponService;
private final AffiliateService affiliateService;

	public OrderService(OrderRepository orderRepository, UserRepository userRepository,
			ProductRepository productRepository, ProductVariantRepository variantRepository,
			InventoryService inventoryService, AuditService auditService, CommunicationService communicationService,
			InvoiceService invoiceService, ShippingAutomationService shippingAutomationService,
			PaymentService paymentService, CouponService couponService,
			StaffNotificationService staffNotificationService, ShippingService shippingService,
SecurityValidator securityValidator, ShippingQuoteCache shippingQuoteCache,
OrderStatusHistoryRepository orderStatusHistoryRepository,
AffiliateCommissionService commissionService,
AffiliateCouponService affiliateCouponService, AffiliateService affiliateService) {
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
		this.couponService = couponService;
		this.staffNotificationService = staffNotificationService;
		this.shippingService = shippingService;
		this.securityValidator = securityValidator;
		this.shippingQuoteCache = shippingQuoteCache;
		this.orderStatusHistoryRepository = orderStatusHistoryRepository;
this.commissionService = commissionService;
this.affiliateCouponService = affiliateCouponService;
this.affiliateService = affiliateService;
	}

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

		String userId = (principal != null) ? principal.getId()
				: (request.userId() != null ? request.userId().toString() : null);

		// Guest checkout identity: when there is no authenticated principal and
		// no explicit user, attach the order to an ACTIVE + VERIFIED account
		// matching the checkout e-mail (lookup by e-mail, identity by id). A
		// pending/inactive account is ignored — the order stays guest (user_id
		// null) and is linked later at account verification.
		if (principal == null && userId == null && request.customerEmail() != null
				&& !request.customerEmail().isBlank()) {
			userId = userRepository
					.findByEmail(request.customerEmail().trim())
					.filter(account -> Boolean.TRUE.equals(account.getActive())
							&& Boolean.TRUE.equals(account.getEmailVerified()))
					.map(account -> account.getId().toString())
					.orElse(null);
		}

		String orderId = UUID.randomUUID().toString();
		Order order = Order.builder().id(orderId).userId(userId).source(request.source())
				.orderNumber(request.orderNumber() != null ? request.orderNumber() : generateOrderNumber(orderId))
				.customerName(request.customerName()).customerEmail(request.customerEmail()).status(OrderStatus.PENDING)
				.createdAt(OffsetDateTime.now()).updatedAt(OffsetDateTime.now()).utmSource(request.utmSource())
				.utmMedium(request.utmMedium()).utmCampaign(request.utmCampaign())
				.shippingStreet(request.shippingStreet()).shippingNumber(request.shippingNumber())
				.shippingComplement(request.shippingComplement()).shippingNeighborhood(request.shippingNeighborhood())
				.shippingCity(request.shippingCity()).shippingState(request.shippingState())
				.shippingZipCode(request.shippingZipCode())
				// .shippingCost(request.shippingCost()) // Ignorado: será recalculado abaixo
				.shippingProvider(request.shippingProvider()).shippingServiceId(request.shippingServiceId()).shippingServiceName(request.shippingServiceName())
				.customerDocument(request.customerDocument()).customerPhone(request.customerPhone())
				.installments(request.installments()).paymentMethod(request.paymentMethod()).items(new ArrayList<>())
				.build();

		BigDecimal totalOrder = BigDecimal.ZERO;

		for (CreateOrderRequest.OrderItem itemReq : request.items()) {
			com.atelie.ecommerce.domain.catalog.model.Product product = productRepository.findById(itemReq.productId())
					.orElseThrow(() -> new NotFoundException("Product not found: " + itemReq.productId()));

			if (Boolean.FALSE.equals(product.getActive())) {
				throw new IllegalStateException("O produto não está mais disponível.");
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

            if (variant.getStock() < itemReq.quantity()) {
                throw new IllegalStateException("Estoque insuficiente para '" + variant.getTitle() + "'.");
            }

            inventoryService.addMovement(finalTVariantId, MovementType.OUT, itemReq.quantity(),
                "Sale Order " + order.getId(), order.getId());

			BigDecimal finalPrice = variant.getPrice() != null ? variant.getPrice() : BigDecimal.ZERO;
			BigDecimal itemTotal = finalPrice.multiply(new BigDecimal(itemReq.quantity()));
			totalOrder = totalOrder.add(itemTotal);

			order.getItems()
					.add(OrderItem.builder().id(UUID.randomUUID().toString()).productId(product.getId().toString())
							.variantId(finalTVariantId != null ? finalTVariantId.toString() : null)
							.productName(variant.getTitle()).sku(variant != null ? variant.getSku() : null)
							.productImage(variant != null ? variant.getImageUrl() : null)
				.color(variant != null ? variant.getColor() : null)
				.size(variant != null ? variant.getSize() : null)
				.quantity(itemReq.quantity())
							.price(finalPrice).discount(BigDecimal.ZERO).build());
		}

		order.setTotalAmount(totalOrder);

		// 1. FRETE (via cache com fallback para valor do frontend)
		BigDecimal finalShippingCost = BigDecimal.ZERO;
		String resolvedServiceId = request.shippingServiceId();
		String resolvedServiceName = request.shippingServiceName();

		if (request.shippingZipCode() != null && !request.shippingZipCode().isBlank()) {
			String quoteIdStr = request.shippingQuoteId();
			if (quoteIdStr != null && !quoteIdStr.isBlank()) {
				try {
					UUID quoteId = UUID.fromString(quoteIdStr);
					var cachedQuote = shippingQuoteCache.findById(quoteId);
					if (cachedQuote.isPresent()) {
						var quote = cachedQuote.get();
						if (quote.eligible() && quote.options() != null && !quote.options().isEmpty()) {
							var matchedOption = quote.options().stream()
									.filter(match -> match.id() != null && match.id().equals(request.shippingServiceId()))
									.findFirst();
							if (matchedOption.isPresent()) {
								var option = matchedOption.get();
								finalShippingCost = option.price();
								resolvedServiceId = option.id();
								resolvedServiceName = option.name();
							} else {
								var firstOption = quote.options().get(0);
								finalShippingCost = quote.shippingCost() != null
										? quote.shippingCost()
										: firstOption.price();
								resolvedServiceId = firstOption.id();
								resolvedServiceName = firstOption.name();
							}
							log.info("Frete resolvido via cache (quoteId: {}): R$ {}", quoteId, finalShippingCost);
						} else {
							finalShippingCost = request.shippingCost() != null ? request.shippingCost() : BigDecimal.ZERO;
							log.info("Cache hit mas cotação não elegível. Usando valor do frontend: R$ {}", finalShippingCost);
						}
					} else {
						finalShippingCost = request.shippingCost() != null ? request.shippingCost() : BigDecimal.ZERO;
						log.warn("Cache miss para quoteId {}. Usando valor do frontend: R$ {}", quoteId, finalShippingCost);
					}
				} catch (IllegalArgumentException exception) {
					finalShippingCost = request.shippingCost() != null ? request.shippingCost() : BigDecimal.ZERO;
					log.warn("quoteId inválido '{}'. Usando valor do frontend: R$ {}", quoteIdStr, finalShippingCost);
				}
			} else {
				finalShippingCost = request.shippingCost() != null ? request.shippingCost() : BigDecimal.ZERO;
				log.info("quoteId não informado. Usando valor do frontend: R$ {}", finalShippingCost);
			}
		}
		order.setShippingCost(finalShippingCost);
		order.setShippingServiceId(resolvedServiceId);
		order.setShippingServiceName(resolvedServiceName);

		// Extrair data estimada de entrega da cotação real (se disponível)
		if (request.shippingQuoteId() != null && !request.shippingQuoteId().isBlank()) {
			try {
				UUID quoteIdForDelivery = UUID.fromString(request.shippingQuoteId());
				var cachedQuoteForDelivery = shippingQuoteCache.findById(quoteIdForDelivery);
				if (cachedQuoteForDelivery.isPresent() && cachedQuoteForDelivery.get().options() != null) {
					var matchedDeliveryOption = cachedQuoteForDelivery.get().options().stream()
							.filter(option -> option.id() != null && option.id().equals(request.shippingServiceId()))
							.findFirst();
					if (matchedDeliveryOption.isPresent() && matchedDeliveryOption.get().deliveryTime() != null
							&& matchedDeliveryOption.get().deliveryTime() > 0) {
						order.setEstimatedDeliveryDate(
								OffsetDateTime.now().plusDays(matchedDeliveryOption.get().deliveryTime()));
					}
				}
			} catch (IllegalArgumentException exception) {
				log.warn("Não foi possível extrair prazo de entrega do quoteId {}", request.shippingQuoteId());
			}
		}

		// 2. RE-CÁLCULO DE DESCONTO (Zero Trust)
		BigDecimal finalDiscount = BigDecimal.ZERO;

        // Desconto por Cupom
        if (request.couponCode() != null && !request.couponCode().isBlank()) {
            CouponValidationResult validation = couponService.validate(request.couponCode(), request.userId(),
                    totalOrder, order.getItems().stream().map(OrderItem::getProductId).collect(Collectors.toList()),
                    request.paymentMethod());

			if (validation.valid()) {
				finalDiscount = validation.discountAmount();
				log.info("Cupom {} aplicado com sucesso. Desconto: {}", request.couponCode(), finalDiscount);
			} else {
				log.warn("Tentativa de uso de cupom inválido: {}. Motivo: {}", request.couponCode(),
						validation.message());
				throw new IllegalArgumentException("Cupom " + request.couponCode() + " inválido: " + validation.message());
			}
		}

		// Desconto de PIX (5% fixo). Os descontos são SOMADOS: o PIX incide sobre o
		// subtotal cheio (não sobre o subtotal já reduzido pelo cupom), de modo que
		// cupom 25% + PIX 5% = 30% do subtotal.
		if ("pix".equalsIgnoreCase(request.paymentMethod())) {
			BigDecimal pixBase = totalOrder;
			if (pixBase.compareTo(BigDecimal.ZERO) > 0) {
				BigDecimal pixDiscount = pixBase.multiply(new BigDecimal("0.05"))
						.setScale(2, java.math.RoundingMode.HALF_UP);
				finalDiscount = finalDiscount.add(pixDiscount);
				log.info("Aplicando desconto de 5% PIX sobre R$ {}: R$ {}", pixBase, pixDiscount);
			}
		}

        // Defense-in-depth: if the combined discount still exceeds the cap
        // (should not happen — CouponService.validate() already rejects — but
        // protects against bypasses or future regressions), throw instead of
        // silently truncating. This prevents the FRETE15-style divergence where
        // the frontend shows one total but the backend charges another.
        boolean pixEligible = "pix".equalsIgnoreCase(request.paymentMethod());
        BigDecimal maxDiscount = CouponDiscountPolicy.calculateEffectiveCap(totalOrder, pixEligible);
        if (finalDiscount.compareTo(maxDiscount) > 0) {
            throw new IllegalStateException(
                    "Desconto de R$ " + finalDiscount + " excede o limite de "
                            + CouponDiscountPolicy.formatCapPercent(pixEligible)
                            + " do subtotal (R$ " + maxDiscount + ").");
        }

		order.setDiscount(finalDiscount);
		order.setCouponCode(request.couponCode());

		Order saved = orderRepository.save(order);

		recordStatusHistory(saved, "Pedido realizado com sucesso");

		// Notificação Staff
		Map<String, Object> staffCtx = new HashMap<>();
		staffCtx.put("order_id", saved.getOrderNumber() != null ? saved.getOrderNumber() : saved.getId());
		staffCtx.put("customer_name", saved.getCustomerName());
		staffCtx.put("total_amount", saved.getTotalAmount()
				.add(saved.getShippingCost() != null ? saved.getShippingCost() : BigDecimal.ZERO)
				.subtract(saved.getDiscount() != null ? saved.getDiscount() : BigDecimal.ZERO).toString());
		staffCtx.put("order_items",
				EmailTemplateRenderer.buildStaffItemsTable(saved.getItems()));
		staffNotificationService.notifyStaff(StaffNotificationType.ORDER_PLACED, staffCtx);

		if (saved.getCustomerEmail() != null) {
			Map<String, Object> customerCtx = buildOrderEmailContext(saved);
			customerCtx.put("order_items",
					EmailTemplateRenderer.buildCustomerItemsHtml(saved.getItems()));
			communicationService.sendAutomation(AutomationType.ORDER_CONFIRM, saved.getCustomerEmail(), customerCtx);
		}

		auditService.log(com.atelie.ecommerce.domain.audit.model.AuditAction.CREATE,
				com.atelie.ecommerce.domain.audit.model.AuditResource.ORDER, saved.getId(),
				"Order created for customer " + order.getCustomerName(), principal);

		return saved;
	}

	private void recordStatusHistory(Order order, String description) {
		OrderStatusHistoryEntity entity = new OrderStatusHistoryEntity();
		entity.setOrderId(UUID.fromString(order.getId()));
		entity.setStatus(order.getStatus());
		entity.setCreatedAt(OffsetDateTime.now());
		entity.setDescription(description);
		orderStatusHistoryRepository.save(entity);
	}

	@Transactional
	public void processPaymentNotification(UUID orderId, BigDecimal paidAmount, String status,
			String externalPaymentId) {
		Order order = orderRepository.findById(orderId.toString())
				.orElseThrow(() -> new NotFoundException("Pedido não encontrado"));

		if ("approved".equalsIgnoreCase(status)) {
			BigDecimal expectedAmount = order.getFinalTotal();
			BigDecimal diff = expectedAmount.subtract(paidAmount != null ? paidAmount : BigDecimal.ZERO).abs();

			if (paidAmount == null
					|| (paidAmount.compareTo(expectedAmount) < 0 && diff.compareTo(new BigDecimal("0.02")) > 0)) {
				log.error("Tentativa de aprovação com valor insuficiente. Pedido: {}, Esperado: {}, Pago: {}", orderId,
						expectedAmount, paidAmount);
				throw new java.lang.SecurityException("Valor pago insuficiente para o pedido " + orderId);
			}

			UserPrincipal systemPrincipal = UserPrincipal.create("SYSTEM", "Order System", "system@atelie.com", null,
					List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_ADMIN")),
					false);
			try {
				this.updatePaymentInfo(orderId, externalPaymentId);
				// Persist the actual amount charged by the provider so refunds can target
				// the real value instead of the locally calculated finalTotal.
				order.setPaidAmount(paidAmount);
				orderRepository.save(order);
				this.approveOrder(orderId, systemPrincipal);
			} catch (Exception exception) {
				sendOrderPaymentUpdateFailedAlert(orderId, order.getCustomerName(), exception.getMessage());
				throw exception;
			}
		} else if ("rejected".equalsIgnoreCase(status) || "cancelled".equalsIgnoreCase(status)) {
			if (order.getCustomerEmail() != null) {
				Map<String, Object> rejectCtx = new HashMap<>();
				rejectCtx.put("customer_name", order.getCustomerName());
				rejectCtx.put("order_id", order.getOrderNumber() != null ? order.getOrderNumber() : order.getId());
				rejectCtx.put("status_message", "Pagamento " + status);
				rejectCtx.put("checkout_link", "");
				communicationService.sendAutomation(AutomationType.PAYMENT_REJECTED, order.getCustomerEmail(), rejectCtx);
			}
			UserPrincipal systemPrincipal = UserPrincipal.create("SYSTEM", "Order System", "system@atelie.com", null,
					List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_ADMIN")),
					false);
			this.cancelOrder(orderId, "Pagamento " + status, systemPrincipal);
		}
	}

	@Transactional
	public void approveOrder(UUID orderId, UserPrincipal principal) {
		Order order = orderRepository.findById(orderId.toString())
				.orElseThrow(() -> new NotFoundException("Pedido não encontrado"));

		if (order.getStatus() == OrderStatus.PAID)
			return;

		order.setStatus(OrderStatus.PAID);
		orderRepository.save(order);

		recordStatusHistory(order, "Pagamento confirmado");

		if (order.getCouponCode() != null && !order.getCouponCode().isBlank()) {
			UUID userId = order.getUserId() != null ? UUID.fromString(order.getUserId()) : null;
			// Guest orders (no account) are tracked by the checkout e-mail, so the
			// per-user coupon limit also applies to accountless purchases.
			couponService.incrementUsage(order.getCouponCode(), userId, UUID.fromString(order.getId()),
					order.getCustomerEmail());

			// Integrar comissão do criador
			try {
				handleAffiliateCommission(order);
			} catch (Exception exception) {
				log.error("Erro ao processar comissão do criador para o pedido {}", order.getId(), exception);
			}
		}

		auditService.log(com.atelie.ecommerce.domain.audit.model.AuditAction.UPDATE,
				com.atelie.ecommerce.domain.audit.model.AuditResource.ORDER, order.getId(),
				"Order marked as PAID (Approved)", principal);

		if (order.getCustomerEmail() != null) {
			Map<String, Object> emailCtx = buildOrderEmailContext(order);
			emailCtx.put("order_items",
					EmailTemplateRenderer.buildCustomerItemsHtml(order.getItems()));
			communicationService.sendAutomation(AutomationType.ORDER_PAYMENT_CONFIRMED, order.getCustomerEmail(),
					emailCtx);
		}

		Map<String, Object> payStaffCtx = new HashMap<>();
		payStaffCtx.put("order_id", order.getOrderNumber() != null ? order.getOrderNumber() : order.getId());
		payStaffCtx.put("customer_name", order.getCustomerName());
		staffNotificationService.notifyStaff(StaffNotificationType.ORDER_PAYMENT_CONFIRMED, payStaffCtx);

		invoiceService.emitInvoiceForOrder(UUID.fromString(order.getId()));
		shippingAutomationService.automateShipping(order);
	}

private void handleAffiliateCommission(Order order) {
if (order.getCouponCode() == null || order.getCouponCode().isBlank()) {
return;
}
affiliateCouponService.findByCode(order.getCouponCode()).ifPresent(affiliateCoupon -> {
try {
Affiliate affiliate = affiliateService.findById(affiliateCoupon.getAffiliateId());
if (AffiliateStatus.APPROVED.equals(affiliate.getStatus())) {
BigDecimal shipping = order.getShippingCost() != null ? order.getShippingCost()
: BigDecimal.ZERO;
BigDecimal productSubtotal = order.getTotalAmount().subtract(shipping);

BigDecimal commissionValue = AffiliateCommission.calculateCommission(productSubtotal,
affiliate.getCommissionRate());

commissionService.recordCommission(affiliate.getId(), UUID.fromString(order.getId()),
commissionValue);
log.info("Comissão de R$ {} registrada para o criador {} pelo pedido {}", commissionValue,
affiliate.getId(), order.getId());
}
} catch (Exception exception) {
log.error("Falha ao registrar comissão para o criador no pedido {}", order.getId(), exception);
}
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

		recordStatusHistory(order, "Saiu para envio");

		auditService.log(com.atelie.ecommerce.domain.audit.model.AuditAction.UPDATE,
				com.atelie.ecommerce.domain.audit.model.AuditResource.ORDER, order.getId(), "Order marked as SHIPPED",
				principal);

		if (order.getCustomerEmail() != null) {
			Map<String, Object> emailCtx = buildOrderEmailContext(order);
			emailCtx.put("tracking_url", order.getTrackingCode() != null ? order.getTrackingCode() : "Dispon\u00edvel no site");
			emailCtx.put("order_items",
					EmailTemplateRenderer.buildCustomerItemsHtml(order.getItems()));
			communicationService.sendAutomation(AutomationType.ORDER_SHIPPED, order.getCustomerEmail(), emailCtx);
		}

		Map<String, Object> shipStaffCtx = new HashMap<>();
		shipStaffCtx.put("order_id", order.getOrderNumber() != null ? order.getOrderNumber() : order.getId());
		shipStaffCtx.put("customer_name", order.getCustomerName());
		staffNotificationService.notifyStaff(StaffNotificationType.ORDER_SHIPPED, shipStaffCtx);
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

		recordStatusHistory(order, "A caminho da sua casa");

		auditService.log(com.atelie.ecommerce.domain.audit.model.AuditAction.UPDATE,
				com.atelie.ecommerce.domain.audit.model.AuditResource.ORDER, order.getId(),
				"Order marked as OUT_FOR_DELIVERY", principal);

		if (order.getCustomerEmail() != null) {
			Map<String, Object> emailCtx = buildOrderEmailContext(order);
			emailCtx.put("tracking_url", order.getTrackingCode());
			emailCtx.put("order_items",
					EmailTemplateRenderer.buildCustomerItemsHtml(order.getItems()));
			communicationService.sendAutomation(AutomationType.ORDER_OUT_FOR_DELIVERY, order.getCustomerEmail(),
					emailCtx);
		}

		Map<String, Object> outStaffCtx = new HashMap<>();
		outStaffCtx.put("order_id", order.getOrderNumber() != null ? order.getOrderNumber() : order.getId());
		outStaffCtx.put("customer_name", order.getCustomerName());
		staffNotificationService.notifyStaff(StaffNotificationType.ORDER_OUT_FOR_DELIVERY, outStaffCtx);
	}

	@Transactional
	public void markAsDelivered(UUID orderId, UserPrincipal principal) {
		Order order = orderRepository.findById(orderId.toString())
				.orElseThrow(() -> new NotFoundException("Pedido não encontrado"));

		if (principal == null
				|| (!principal.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"))
						&& !principal.getId().equals(order.getUserId()))) {
			throw new ForbiddenException("Você não tem permissão.");
		}

		order.setStatus(OrderStatus.DELIVERED);
		orderRepository.save(order);

		recordStatusHistory(order, "Pedido entregue com sucesso");

		auditService.log(com.atelie.ecommerce.domain.audit.model.AuditAction.UPDATE,
				com.atelie.ecommerce.domain.audit.model.AuditResource.ORDER, order.getId(), "Order marked as DELIVERED",
				principal);

		if (order.getCustomerEmail() != null) {
			Map<String, Object> emailCtx = buildOrderEmailContext(order);
			emailCtx.put("order_items",
					EmailTemplateRenderer.buildCustomerItemsHtml(order.getItems()));
			communicationService.sendAutomation(AutomationType.ORDER_DELIVERED, order.getCustomerEmail(), emailCtx);
		}

		Map<String, Object> deliverStaffCtx = new HashMap<>();
		deliverStaffCtx.put("order_id", order.getOrderNumber() != null ? order.getOrderNumber() : order.getId());
		deliverStaffCtx.put("customer_name", order.getCustomerName());
		staffNotificationService.notifyStaff(StaffNotificationType.ORDER_DELIVERED, deliverStaffCtx);
	}

	@Transactional
	private void sendOrderPaymentUpdateFailedAlert(UUID orderId, String customerName, String reason) {
		if (staffNotificationService == null || alertDeduplicationService == null) {
			return;
		}
		String alertKey = "ORDER_PAYMENT_UPDATE_FAILED:" + (orderId == null ? "NA" : orderId.toString());
		if (!alertDeduplicationService.shouldSend(alertKey, com.atelie.ecommerce.application.service.notification.AlertDeduplicationService.P1_WINDOW,
				System.currentTimeMillis())) {
			return;
		}
		try {
			java.util.Map<String, Object> context = new java.util.HashMap<>();
			context.put("order_id", orderId == null ? "" : orderId.toString());
			context.put("customer_name", customerName == null ? "" : customerName);
			context.put("reason", reason == null ? "" : reason);
			staffNotificationService.notifyStaff(
					com.atelie.ecommerce.domain.notification.model.StaffNotificationType.ORDER_PAYMENT_UPDATE_FAILED, context);
		} catch (Exception ignored) {
		}
	}

	public void cancelOrder(UUID orderId, String reason, UserPrincipal principal) {
		Order order = orderRepository.findById(orderId.toString())
				.orElseThrow(() -> new NotFoundException("Pedido não encontrado"));

		if (principal == null
				|| (!principal.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"))
						&& !principal.getId().equals(order.getUserId()))) {
			throw new ForbiddenException("Você não tem permissão.");
		}

		// Idempotency: mirrors approveOrder's early-return on PAID. Without this,
		// duplicated internal calls (e.g. webhook retry that bypasses the dedupe)
		// would double-count stock movements and re-notify staff.
		if (order.getStatus() == OrderStatus.CANCELED) {
			return;
		}

		// Coupon usage is incremented only at approveOrder (when status PAID).
		// Mirror that here: release the usage only when the order was already PAID,
		// so the customer can use the coupon again after a refund/cancel.
		boolean wasPaid = order.getStatus() == OrderStatus.PAID;

		if (wasPaid) {
			this.refundOrder(orderId, principal);
		}

        for (OrderItem item : order.getItems()) {
            if (item.getVariantId() != null) {
                inventoryService.addMovement(UUID.fromString(item.getVariantId()),
                    com.atelie.ecommerce.domain.inventory.MovementType.IN, item.getQuantity(),
                    "Cancelamento do pedido " + order.getId(), order.getId());
            }
        }

		order.setStatus(OrderStatus.CANCELED);
		order.setCancelReason(reason);
		orderRepository.save(order);

		recordStatusHistory(order, "Pedido cancelado" + (reason != null ? " — " + reason : ""));

		if (wasPaid && order.getCouponCode() != null && !order.getCouponCode().isBlank()) {
			UUID userId = order.getUserId() != null ? UUID.fromString(order.getUserId()) : null;
			try {
				// Release the usage with the same identity it was recorded with:
				// guest orders (no account) by the checkout e-mail, logged orders
				// by the legacy account path.
				if (userId != null) {
					couponService.decrementUsage(order.getCouponCode(), userId);
				} else {
					couponService.decrementUsage(order.getCouponCode(), null, order.getCustomerEmail());
				}
			} catch (Exception exception) {
				log.error("Falha ao liberar uso do cupom {} no cancelamento do pedido {}",
						order.getCouponCode(), order.getId(), exception);
			}
		}

		// Notificação Staff
		Map<String, Object> staffCtx = new HashMap<>();
		staffCtx.put("order_id", order.getOrderNumber() != null ? order.getOrderNumber() : order.getId());
		staffCtx.put("customer_name", order.getCustomerName());
		staffCtx.put("reason", reason != null ? reason : "Não especificado");
		staffCtx.put("order_items",
				EmailTemplateRenderer.buildStaffItemsTable(order.getItems()));
		staffNotificationService.notifyStaff(StaffNotificationType.ORDER_CANCELLED, staffCtx);

		if (order.getCustomerEmail() != null) {
			Map<String, Object> cancelCtx = buildOrderEmailContext(order);
			cancelCtx.put("reason", reason != null ? reason : "N\u00e3o especificado");
			cancelCtx.put("order_items",
					EmailTemplateRenderer.buildCustomerItemsHtml(order.getItems()));
			communicationService.sendAutomation(AutomationType.ORDER_CANCELLED, order.getCustomerEmail(), cancelCtx);
		}
	}

	/**
	 * Builds the enriched context map for customer-facing order emails.
	 * Includes all placeholders needed by orderFinancialSummary
	 * (subtotal, shipping, discount, payment method, shipping provider,
	 * estimated delivery date) while preserving backward compatibility.
	 */
	private Map<String, Object> buildOrderEmailContext(final Order order) {
		Map<String, Object> context = new HashMap<>();
		String orderId = order.getOrderNumber() != null ? order.getOrderNumber() : order.getId();
		context.put("customer_name", order.getCustomerName());
		context.put("order_id", orderId);

		BigDecimal subtotal = order.getTotalAmount() != null ? order.getTotalAmount() : BigDecimal.ZERO;
		BigDecimal shipping = order.getShippingCost() != null ? order.getShippingCost() : BigDecimal.ZERO;
		BigDecimal discount = order.getDiscount() != null ? order.getDiscount() : BigDecimal.ZERO;

		context.put("subtotal_amount", EmailTemplateRenderer.formatCurrency(subtotal));
		context.put("total_amount", EmailTemplateRenderer.formatCurrency(subtotal.add(shipping).subtract(discount)));

		if (shipping.compareTo(BigDecimal.ZERO) > 0) {
			context.put("shipping_amount", EmailTemplateRenderer.formatCurrency(shipping));
			String serviceDetail = "";
			if (order.getShippingServiceName() != null && !order.getShippingServiceName().isBlank()) {
				serviceDetail = " (" + order.getShippingServiceName() + ")";
			}
			context.put("shipping_service_detail", serviceDetail);
		}

		if (discount.compareTo(BigDecimal.ZERO) > 0) {
			context.put("discount_amount", EmailTemplateRenderer.formatCurrency(discount));
		}

		if (order.getPaymentMethod() != null && !order.getPaymentMethod().isBlank()) {
			String method = order.getPaymentMethod();
			String methodLabel = switch (method.toUpperCase()) {
				case "CREDIT_CARD" -> "Cart\u00e3o de Cr\u00e9dito";
				case "PIX" -> "Pix";
				case "BOLETO" -> "Boleto Banc\u00e1rio";
				case "DEBIT_CARD" -> "Cart\u00e3o de D\u00e9bito";
				case "BANK_TRANSFER" -> "Transfer\u00eancia Banc\u00e1ria";
				default -> method;
			};
			if (order.getInstallments() != null && order.getInstallments() > 1) {
				methodLabel += " em " + order.getInstallments() + "x";
			}
			context.put("payment_method_label", methodLabel);
		}

		if (order.getShippingProvider() != null && !order.getShippingProvider().isBlank()) {
			String provider = order.getShippingProvider();
			String service = order.getShippingServiceName() != null ? order.getShippingServiceName() : "";
			String detail;
			if ("MELHOR_ENVIO".equalsIgnoreCase(provider)) {
				detail = "Melhor Envio" + (service.isEmpty() ? "" : " \u2014 " + service);
			} else {
				detail = provider + (service.isEmpty() ? "" : " \u2014 " + service);
			}
			context.put("shipping_provider_detail", detail);
		}

		if (order.getEstimatedDeliveryDate() != null) {
			String formatted = order.getEstimatedDeliveryDate()
					.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
			context.put("estimated_delivery", formatted);
		}

		return context;
	}

	@Transactional(readOnly = true)
	public Page<Order> getAllOrders(Pageable pageable) {
		return orderRepository.findAll(pageable);
	}

	@Transactional(readOnly = true)
	public Page<Order> getUserOrders(UUID userIdentifier, Pageable pageable, UserPrincipal principal) {
		if (principal == null
				|| (!principal.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"))
						&& !principal.getId().equals(userIdentifier.toString()))) {
			throw new ForbiddenException("Você não tem permissão.");
		}
		return orderRepository.findByUserId(userIdentifier.toString(), pageable);
	}

	@Transactional(readOnly = true)
	public Order getOrderById(UUID orderId, UserPrincipal principal) {
		Order order = orderRepository.findByIdWithDetails(orderId.toString())
				.orElseThrow(() -> new NotFoundException("Pedido não encontrado"));

		if (principal == null
				|| (!principal.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"))
						&& !principal.getId().equals(order.getUserId()))) {
			throw new ForbiddenException("Você não tem permissão.");
		}
		return order;
	}

	@Transactional
	public void updatePaymentInfo(UUID orderId, String externalPaymentId) {
		updatePaymentInfo(orderId, externalPaymentId, null);
	}

	/**
	 * Vincula o id externo do pagamento ao pedido e, quando informado, persiste o
	 * valor efetivamente cobrado pelo provedor ({@code paidAmount}, com juros de
	 * parcelamento). Chamado na criação do checkout para cartão aprovado de forma
	 * síncrona; o webhook também persiste o paidAmount na confirmação assíncrona
	 * (ex.: PIX), onde {@code paidAmount} chega null aqui.
	 *
	 * @param paidAmount valor cobrado com juros; ignorado quando null.
	 */
	@Transactional
	public void updatePaymentInfo(UUID orderId, String externalPaymentId, BigDecimal paidAmount) {
		Order order = orderRepository.findById(orderId.toString())
				.orElseThrow(() -> new NotFoundException("Pedido não encontrado"));
		order.setPaymentIdExternal(externalPaymentId);
		if (paidAmount != null) {
			order.setPaidAmount(paidAmount);
		}
		orderRepository.save(order);
	}

	@Transactional
	public Order refundOrder(UUID orderId, UserPrincipal principal) {
		return refundOrder(orderId, null, principal);
	}

	/**
	 * Issues a refund for an order. When {@code amount} is null, refunds the
	 * full paid amount (or {@code finalTotal} as fallback for legacy orders
	 * without {@code paidAmount}). Pass a smaller value for a partial refund.
	 *
	 * @param orderId   order to refund; must not be null
	 * @param amount    explicit amount to refund; null means full refund
	 * @param principal authenticated user invoking the refund
	 * @return the updated Order
	 */
	@Transactional
	public Order refundOrder(UUID orderId, BigDecimal amount, UserPrincipal principal) {
		Order order = orderRepository.findById(orderId.toString())
				.orElseThrow(() -> new NotFoundException("Pedido não encontrado"));

		// Idempotency: if a refund was already executed for this order, return the
		// existing record without hitting the payment provider again. This prevents
		// double-refunds when concurrent callers (webhook retry + admin click) race.
		if (order.getRefundId() != null && !order.getRefundId().isBlank()) {
			log.info("Refund already recorded for order {} (refundId={}). Skipping duplicate call.", orderId,
					order.getRefundId());
			return order;
		}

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
				log.error(
						"Não foi possível recuperar o paymentIdExternal para o pedido {}. Estorno não pode ser processado automaticamente.",
						orderId);
				throw new PaymentProcessingException(
						"Não foi possível localizar o pagamento no Mercado Pago. O estorno automático requer o ID do pagamento.");
			}
		}

		// Refund the actual amount the provider charged (paidAmount) when known.
		// Fall back to finalTotal for legacy orders. A non-null amount overrides
		// for partial refunds.
		BigDecimal refundAmount = amount != null ? amount
				: (order.getPaidAmount() != null ? order.getPaidAmount() : order.getFinalTotal());
		TransactionResult result = paymentService.refundPayment(paymentIdExternal, refundAmount);
		if (result.isError()) {
			String errorMessage = result.getErrorMessage() != null ? result.getErrorMessage() : "Erro desconhecido";

			if (errorMessage.contains("not valid for the current payment state") || errorMessage.contains("2063")) {
				log.warn(
						"Mercado Pago informou que o pagamento já não permite estorno (provavelmente já estornado). Sincronizando estado local para pedido {}.",
						orderId);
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
	public String generateShippingLabel(UUID orderId) {
		Order order = orderRepository.findById(orderId.toString()).orElseThrow(() -> new NotFoundException("Pedido não encontrado"));

		if (!"MELHOR_ENVIO".equalsIgnoreCase(order.getShippingProvider())) {
			throw new IllegalStateException("Pedido não utiliza Melhor Envio");
		}

		shippingAutomationService.automateShipping(order, false);

		String labelUrl = order.getLabelUrlMe();
		orderRepository.save(order);

		if (labelUrl == null || labelUrl.isBlank()) {
			log.error("Falha ao gerar etiqueta para o pedido {}. LabelUrl não foi gerada. Verifique se o CEP do vendedor está configurado e se os produtos têm dimensões.", orderId);
			throw new com.atelie.ecommerce.domain.exception.ShippingException(
					"Falha ao gerar etiqueta para o pedido " + order.getId() + ". "
					+ "A URL da etiqueta não foi retornada. Verifique os logs do servidor.");
		}

		return labelUrl;
	}

	@Transactional
	public void clearLabelFields(UUID orderId) {
		Order order = orderRepository.findById(orderId.toString())
				.orElseThrow(() -> new NotFoundException("Pedido não encontrado"));
		order.setLabelUrlMe(null);
		order.setTrackingCode(null);
		order.setShippingIdExternal(null);
		order.setDocumentExpiryDate(null);
		orderRepository.save(order);
	}

	/**
	 * Retrieves the external shipping ID (Melhor Envio ID) for an order.
	 *
	 * @param orderId the internal order UUID
	 * @return the Melhor Envio external shipping ID
	 * @throws NotFoundException if order not found
	 * @throws IllegalStateException if order has no external shipping ID
	 */
	@Transactional(readOnly = true)
	public String getShippingExternalId(UUID orderId) {
		Order order = orderRepository.findById(orderId.toString())
				.orElseThrow(() -> new NotFoundException("Pedido não encontrado"));
		if (order.getShippingIdExternal() == null || order.getShippingIdExternal().isBlank()) {
			throw new IllegalStateException("Pedido sem ID externo de frete. Gere a etiqueta primeiro.");
		}
		return order.getShippingIdExternal();
	}

	@Transactional
	public Order updateOrderShipping(UUID orderId, String trackingCode, String labelUrlCustom) {
		Order order = orderRepository.findById(orderId.toString())
				.orElseThrow(() -> new NotFoundException("Pedido não encontrado"));

		if (trackingCode != null) {
			order.setTrackingCode(trackingCode);
		}
		if (labelUrlCustom != null) {
			order.setLabelUrlCustom(labelUrlCustom);
		}

		return orderRepository.save(order);
	}

	/**
	 * Gera número do pedido em Base36 com 13 caracteres fixos (padding de zeros à
	 * esquerda). Base36 usa dígitos (0-9) e letras (A-Z), resultando em IDs curtos
	 * e únicos. Utiliza os últimos 16 hex do UUID para maior unicidade.
	 *
	 * @param idString
	 *            ID do pedido (UUID)
	 * @return Número do pedido formatado em Base36 (ex: "1PBCVY7P6LGCG")
	 */
	private String generateOrderNumber(String idString) {
		try {
			// Remover hifens do UUID e pegar últimos 16 caracteres hex (mais únicos)
			String cleanId = idString.replace("-", "");
			long hash = Long.parseLong(cleanId.substring(cleanId.length() - 16), 16);

			// Converter para Base36 e aplicar padding para 13 caracteres
			String base36 = Long.toString(Math.abs(hash), 36).toUpperCase();
			return String.format("%13s", base36).replace(' ', '0');
		} catch (Exception exception) {
			// Fallback: UUID aleatório formatado em Base36 com 13 chars
			String fallback = Long.toString(Math.abs(UUID.randomUUID().getLeastSignificantBits()), 36).toUpperCase();
			return String.format("%13s", fallback).replace(' ', '0');
		}
	}
}
