package com.atelie.ecommerce.application.service.order;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.affiliate.AffiliateCommissionService;
import com.atelie.ecommerce.application.service.affiliate.AffiliateCouponService;
import com.atelie.ecommerce.application.service.affiliate.AffiliateService;
import com.atelie.ecommerce.application.service.fiscal.InvoiceService;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.application.service.notification.StaffNotificationService;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.application.service.shipping.ShippingService;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.catalog.repository.ProductRepository;
import com.atelie.ecommerce.domain.catalog.repository.ProductVariantRepository;
import com.atelie.ecommerce.domain.exception.ForbiddenException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;
import com.atelie.ecommerce.domain.order.dto.CreateOrderRequest;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.domain.payment.model.TransactionResult;
import com.atelie.ecommerce.domain.shipping.gateway.ShippingQuoteCache;
import com.atelie.ecommerce.infrastructure.persistence.order.OrderStatusHistoryRepository;

@ExtendWith(MockitoExtension.class)
class OrderServiceCoverageTest {

	@Mock
	private OrderRepository orderRepository;
	@Mock
	private ProductRepository productRepository;
	@Mock
	private ProductVariantRepository variantRepository;
	@Mock
	private InventoryService inventoryService;
	@Mock
	private PaymentService paymentService;
	@Mock
	private CommunicationService communicationService;
	@Mock
	private InvoiceService invoiceService;
	@Mock
	private CouponService couponService;
	@Mock
	private ShippingAutomationService shippingAutomationService;
	@Mock
	private com.atelie.ecommerce.application.service.audit.AuditService auditService;
	@Mock
	private StaffNotificationService staffNotificationService;
	@Mock
	private com.atelie.ecommerce.domain.common.validation.SecurityValidator securityValidator;
	@Mock
	private UserRepository userRepository;
	@Mock
	private ShippingService shippingService;
	@Mock
	private ShippingQuoteCache shippingQuoteCache;
	@Mock
	private OrderStatusHistoryRepository orderStatusHistoryRepository;
	@Mock
	private AffiliateCommissionService commissionService;
	@Mock
	private AffiliateCouponService affiliateCouponService;
	@Mock
	private AffiliateService affiliateService;

	@InjectMocks
	private OrderService orderService;

	private UUID userId;
	private UUID productId;
	private UUID variantId;
	private Product product;
	private ProductVariant variant;

	@BeforeEach
	void setUp() {
		userId = UUID.randomUUID();
		productId = UUID.randomUUID();
		variantId = UUID.randomUUID();

		lenient().doNothing().when(securityValidator).validateField(anyString(), anyString(), anyBoolean(),
				anyBoolean(), anyBoolean());

		product = Product.builder().id(productId).build();
		variant = ProductVariant.builder().id(variantId).price(new BigDecimal("100.00")).stock(10).build();
	}

	@Test
	@DisplayName("refundOrder: Sucesso")
	void refundOrder_Success() {
		Order order = createMockOrder(OrderStatus.PAID, "C", "E");
		order.setTotalAmount(new BigDecimal("100.00"));
		when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));

		TransactionResult result = TransactionResult.builder().error(false).status("refunded")
				.rawPayload(Map.of("refund_id", "REF-123")).build();
		when(paymentService.refundPayment(any(), any())).thenReturn(result);
		when(orderRepository.save(any())).thenReturn(order);

		Order saved = orderService.refundOrder(UUID.fromString(order.getId()), null);
		assertEquals("REF-123", saved.getRefundId());
		assertEquals(OrderStatus.CANCELED, saved.getStatus());
	}

	@Test
	@DisplayName("refundOrder: estorna o valor COM JUROS (paidAmount), não o total base")
	void refundOrder_usesPaidAmountWithInterest() {
		Order order = createMockOrder(OrderStatus.PAID, "C", "E");
		order.setTotalAmount(new BigDecimal("100.00")); // base, sem juros
		order.setShippingCost(BigDecimal.ZERO);
		order.setDiscount(BigDecimal.ZERO);
		order.setPaidAmount(new BigDecimal("110.00")); // efetivamente cobrado em 2x (com juros)
		when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
		when(paymentService.refundPayment(anyString(), any())).thenReturn(TransactionResult.builder().error(false)
				.status("refunded").rawPayload(Map.of("refund_id", "REF-INT")).build());
		when(orderRepository.save(any())).thenReturn(order);

		orderService.refundOrder(UUID.fromString(order.getId()), null);

		org.mockito.ArgumentCaptor<BigDecimal> captor = org.mockito.ArgumentCaptor.forClass(BigDecimal.class);
		verify(paymentService).refundPayment(eq("PAY-123"), captor.capture());
		assertEquals(0, new BigDecimal("110.00").compareTo(captor.getValue()),
				"estorno total deve usar paidAmount (110,00 com juros), nunca o finalTotal base (100,00)");
	}

	@Test
	@DisplayName("refundOrder: Falha no pagamento")
	void refundOrder_Failure() {
		Order order = createMockOrder(OrderStatus.PAID, "C", "E");
		when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));

		TransactionResult result = TransactionResult.builder().error(true).errorMessage("Error").build();
		when(paymentService.refundPayment(any(), any())).thenReturn(result);

		assertThrows(RuntimeException.class, () -> orderService.refundOrder(UUID.fromString(order.getId()), null));
	}

	@Test
	@DisplayName("getAllOrders: Sucesso")
	void getAllOrders_Success() {
		Pageable pageable = PageRequest.of(0, 10);
		when(orderRepository.findAll(pageable)).thenReturn(Page.empty());

		Page<Order> result = orderService.getAllOrders(pageable);
		assertNotNull(result);
	}

	@Test
	@DisplayName("getUserOrders: Sucesso")
	void getUserOrders_Success() {
		when(orderRepository.findByUserId(eq(userId.toString()), any())).thenReturn(Page.empty());

		UserPrincipal principal = UserPrincipal.create(userId.toString(), "User", "u@test.com", null,
				List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false);
		Page<Order> result = orderService.getUserOrders(userId, Pageable.unpaged(), principal);
		assertNotNull(result);
	}

	@Test
	@DisplayName("getUserOrders: Acesso negado")
	void getUserOrders_Forbidden() {
		UserPrincipal other = UserPrincipal.create(UUID.randomUUID().toString(), "Other", "o@test.com", null,
				List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false);
		assertThrows(ForbiddenException.class, () -> orderService.getUserOrders(userId, Pageable.unpaged(), other));
	}

	@Test
	@DisplayName("getOrderById: Sucesso como Admin")
	void getOrderById_Admin_Success() {
		Order order = createMockOrder(OrderStatus.PENDING, "C", "E");
		when(orderRepository.findByIdWithDetails(anyString())).thenReturn(Optional.of(order));

		UserPrincipal admin = UserPrincipal.create(UUID.randomUUID().toString(), "Admin", "admin@test.com", null,
				List.of(new SimpleGrantedAuthority("ROLE_ADMIN")), false);
		Order result = orderService.getOrderById(UUID.fromString(order.getId()), admin);
		assertEquals(order.getId(), result.getId());
	}

	@Test
	@DisplayName("getOrderById: Pedido não encontrado")
	void getOrderById_NotFound() {
		when(orderRepository.findByIdWithDetails(anyString())).thenReturn(Optional.empty());
		UserPrincipal admin = UserPrincipal.create(UUID.randomUUID().toString(), "Admin", "admin@test.com", null,
				List.of(new SimpleGrantedAuthority("ROLE_ADMIN")), false);
		assertThrows(NotFoundException.class, () -> orderService.getOrderById(UUID.randomUUID(), admin));
	}

	@Test
	@DisplayName("updatePaymentInfo: Sucesso")
	void updatePaymentInfo_Success() {
		Order order = createMockOrder(OrderStatus.PENDING, "C", "E");
		when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));

		orderService.updatePaymentInfo(UUID.fromString(order.getId()), "NEW-PAY-ID");
		assertEquals("NEW-PAY-ID", order.getPaymentIdExternal());
		verify(orderRepository).save(order);
	}

	@Test
	@DisplayName("createOrder: Sucesso com cupom + PIX (descontos somados)")
	void createOrder_Success_WithCouponAndPix() {
		// 2 × R$ 100 = subtotal R$ 200; cupom FIXED 10 → finalDiscount cupom = 10;
		// PIX 5% sobre o subtotal cheio (200) → +10.00; total final discount = 20.00
		CreateOrderRequest.OrderItem itemReq = new CreateOrderRequest.OrderItem(productId, variantId, 2);
CreateOrderRequest request = new CreateOrderRequest("WEB", "EXT-123", "Client", "c@e.com", List.of(itemReq),
                null, null, null, null, null, null, null, BigDecimal.ZERO, null, null, null, "PIX", BigDecimal.ZERO, "DESC10",
                userId, null, null, null, null, null, 1, null);

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));
        when(orderRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        Coupon coupon = Coupon.builder().code("DESC10").type(Coupon.CouponType.FIXED).value(new BigDecimal("10.00"))
				.build();
        when(couponService.validate(any(), any(), any(), any(), any()))
                .thenReturn(CouponValidationResult.valid(coupon, new BigDecimal("10.00")));

        Order result = orderService.createOrder(request, null);

        assertNotNull(result);
        assertEquals(0, result.getDiscount().compareTo(new BigDecimal("20.00")),
                "cupom 10 + PIX 5% de 200 (subtotal cheio) = 20.00 somados");
		verify(inventoryService).addMovement(any(), any(), anyInt(), anyString(), anyString());
	}

	@Test
	@DisplayName("createOrder: PIX puro (sem cupom) aplica 5% sobre subtotal")
	void createOrder_PixOnly_FivePercentOfSubtotal() {
		// 2 × R$ 100 = 200; PIX 5% sobre 200 = 10
		CreateOrderRequest.OrderItem itemReq = new CreateOrderRequest.OrderItem(productId, variantId, 2);
CreateOrderRequest request = new CreateOrderRequest("WEB", "EXT-456", "Client", "c@e.com", List.of(itemReq),
                null, null, null, null, null, null, null, BigDecimal.ZERO, null, null, null, "PIX", BigDecimal.ZERO, null,
                userId, null, null, null, null, null, 1, null);

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));
        when(orderRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        Order result = orderService.createOrder(request, null);

        assertNotNull(result);
        assertEquals(0, result.getDiscount().compareTo(new BigDecimal("10.00")),
				"PIX 5% sobre subtotal 200 = 10");
	}

	@Test
	@DisplayName("createOrder: Cupom + cartão (não-PIX) → só cupom, sem PIX")
	void createOrder_CouponWithCardPayment_NoPixDiscount() {
		CreateOrderRequest.OrderItem itemReq = new CreateOrderRequest.OrderItem(productId, variantId, 2);
CreateOrderRequest request = new CreateOrderRequest("WEB", "EXT-789", "Client", "c@e.com", List.of(itemReq),
                null, null, null, null, null, null, null, BigDecimal.ZERO, null, null, null, "card", BigDecimal.ZERO,
                "DESC10", userId, null, null, null, null, null, 1, null);

		when(productRepository.findById(productId)).thenReturn(Optional.of(product));
		when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));
		when(orderRepository.save(any())).thenAnswer(i -> i.getArgument(0));

		Coupon coupon = Coupon.builder().code("DESC10").type(Coupon.CouponType.FIXED).value(new BigDecimal("10.00"))
				.build();
        when(couponService.validate(any(), any(), any(), any(), any()))
                .thenReturn(CouponValidationResult.valid(coupon, new BigDecimal("10.00")));

        Order result = orderService.createOrder(request, null);

        assertEquals(0, result.getDiscount().compareTo(new BigDecimal("10.00")),
                "pagamento em cartão não dispara desconto PIX, só o cupom");
	}

    @Test
    @DisplayName("createOrder: Defense-in-depth throws IllegalStateException when combined discount exceeds cap")
    void createOrder_CombinedDiscountExceedsCapThrowsException() {
        // 2 × R$ 100 = 200; cupom FIXED 95 + PIX 5% × 200 = 10 → 105.00 (somados) > 60.00 cap (30% of 200)
        CreateOrderRequest.OrderItem itemReq = new CreateOrderRequest.OrderItem(productId, variantId, 2);
        CreateOrderRequest request = new CreateOrderRequest("WEB", "EXT-CAP", "Client", "c@e.com", List.of(itemReq),
                null, null, null, null, null, null, null, BigDecimal.ZERO, null, null, null, "PIX", BigDecimal.ZERO, "BIG",
                userId, null, null, null, null, null, 1, null);

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));

        Coupon coupon = Coupon.builder().code("BIG").type(Coupon.CouponType.FIXED).value(new BigDecimal("95.00"))
                .build();
        when(couponService.validate(any(), any(), any(), any(), any()))
                .thenReturn(CouponValidationResult.valid(coupon, new BigDecimal("95.00")));

        assertThrows(IllegalStateException.class, () -> orderService.createOrder(request, null),
                "combined discount exceeding 30% cap must throw IllegalStateException (defense-in-depth)");
    }

 @Test
    @DisplayName("createOrder: Estoque insuficiente")
    void createOrder_InsufficientStock() {
        CreateOrderRequest.OrderItem itemReq = new CreateOrderRequest.OrderItem(productId, variantId, 100);
        CreateOrderRequest request = new CreateOrderRequest("WEB", "EXT-123", "Client", "c@e.com", List.of(itemReq),
                null, null, null, null, null, null, null, BigDecimal.ZERO, null, null, null, "PIX", BigDecimal.ZERO, null,
                userId, null, null, null, null, null, 1, null);

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));

        assertThrows(IllegalStateException.class, () -> orderService.createOrder(request, null));
    }

    /**
     * Bug 3 fix: OrderService must throw IllegalArgumentException when coupon
     * is invalid on re-validation (Zero Trust), instead of silently ignoring it.
     * Previously, an invalid coupon was silently logged and the order was created
     * with zero discount — misleading the customer.
     */
    @Test
    @DisplayName("createOrder: Cupom inválido lança exceção (Zero Trust)")
    void createOrder_InvalidCoupon_ThrowsException() {
        CreateOrderRequest.OrderItem itemReq = new CreateOrderRequest.OrderItem(productId, variantId, 1);
        CreateOrderRequest request = new CreateOrderRequest("WEB", "EXT-123", "Client", "c@e.com", List.of(itemReq),
                null, null, null, null, null, null, null, BigDecimal.ZERO, null, null, null, "PIX", BigDecimal.ZERO,
                "INVALID", userId, null, null, null, null, null, 1, null);

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));
        when(couponService.validate(eq("INVALID"), any(), any(), any(), any()))
                .thenReturn(CouponValidationResult.invalid("Cupom inválido ou expirado."));

        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class,
                () -> orderService.createOrder(request, null));
        assertTrue(thrown.getMessage().contains("INVALID"));
        assertTrue(thrown.getMessage().contains("inválido"));
    }

    /**
     * Bug 1 fix: couponService.validate must receive productId (not OrderItem.id)
     * in the cartProductIds list. This test verifies the correct IDs are passed
     * by capturing the argument and asserting it contains productId values.
     */
    @Test
    @DisplayName("createOrder: Validação de cupom usa productId (não OrderItem.id)")
    void createOrder_CouponValidationUsesProductId() {
        CreateOrderRequest.OrderItem itemReq = new CreateOrderRequest.OrderItem(productId, variantId, 1);
        CreateOrderRequest request = new CreateOrderRequest("WEB", "EXT-123", "Client", "c@e.com", List.of(itemReq),
                null, null, null, null, null, null, null, BigDecimal.ZERO, null, null, null, "PIX", BigDecimal.ZERO,
                "DESC10", userId, null, null, null, null, null, 1, null);

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));
        when(orderRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        Coupon coupon = Coupon.builder().code("DESC10").type(Coupon.CouponType.FIXED)
                .value(new BigDecimal("10.00")).build();
        when(couponService.validate(anyString(), any(), any(), any(), any()))
                .thenReturn(CouponValidationResult.valid(coupon, new BigDecimal("10.00")));

        orderService.createOrder(request, null);

        var cartProductIdsCaptor = org.mockito.ArgumentCaptor.forClass(java.util.List.class);
        verify(couponService).validate(eq("DESC10"), any(), any(), cartProductIdsCaptor.capture(), any());

        @SuppressWarnings("unchecked")
        java.util.List<String> capturedIds = cartProductIdsCaptor.getValue();

        // Must contain productId values, NOT internal OrderItem IDs
        assertTrue(capturedIds.contains(productId.toString()),
                "couponService.validate should receive productId=" + productId + " but got: " + capturedIds);
    }

	@Test
	@DisplayName("approveOrder: Sucesso")
	void approveOrder_Success() {
		Order order = createMockOrder(OrderStatus.PENDING, "C", "E");
		when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));

		orderService.approveOrder(UUID.fromString(order.getId()), null);

		assertEquals(OrderStatus.PAID, order.getStatus());
		verify(invoiceService).emitInvoiceForOrder(any(UUID.class));
		verify(shippingAutomationService).automateShipping(eq(order));
	}

	@Test
	@DisplayName("markAsShipped: Sucesso")
	void markAsShipped_Success() {
		Order order = createMockOrder(OrderStatus.PAID, "C", "E");
		when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));

		orderService.markAsShipped(UUID.fromString(order.getId()), null);

		assertEquals(OrderStatus.SHIPPED, order.getStatus());
		verify(communicationService).sendAutomation(eq(AutomationType.ORDER_SHIPPED), anyString(),
				any(Map.class));
	}

	@Test
	@DisplayName("markAsShipped: Erro se não estiver pago")
	void markAsShipped_NotPaid() {
		Order order = createMockOrder(OrderStatus.PENDING, "C", "E");
		when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));

		assertThrows(IllegalStateException.class,
				() -> orderService.markAsShipped(UUID.fromString(order.getId()), null));
	}

	@Test
	@DisplayName("markAsDelivered: Sucesso")
	void markAsDelivered_Success() {
		Order order = createMockOrder(OrderStatus.OUT_FOR_DELIVERY, "C", "E");
		when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));

		UserPrincipal admin = UserPrincipal.create("admin-123", "Admin", "admin@test.com", null,
				List.of(new SimpleGrantedAuthority("ROLE_ADMIN")), false);

		orderService.markAsDelivered(UUID.fromString(order.getId()), admin);

		assertEquals(OrderStatus.DELIVERED, order.getStatus());
	}

	@Test
	@DisplayName("cancelOrder: PAID com cupom libera o uso para o usuário (decrementUsage)")
	void cancelOrder_WhenPaidWithCoupon_ReleasesCouponUsage() {
		String orderUserId = UUID.randomUUID().toString();
		Order order = Order.builder().id(UUID.randomUUID().toString()).customerName("C").customerEmail("E")
				.status(OrderStatus.PAID).userId(orderUserId).paymentIdExternal("PAY-123").totalAmount(BigDecimal.TEN)
				.couponCode("WELCOME10").items(new ArrayList<>()).build();
		when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
		TransactionResult refundResult = TransactionResult.builder().error(false).status("refunded")
				.rawPayload(Map.of("refund_id", "REF-1")).build();
		when(paymentService.refundPayment(any(), any())).thenReturn(refundResult);
		when(orderRepository.save(any())).thenAnswer(i -> i.getArgument(0));

		UserPrincipal admin = UserPrincipal.create("admin-1", "Admin", "admin@atelie.com", null,
				List.of(new SimpleGrantedAuthority("ROLE_ADMIN")), false);

		orderService.cancelOrder(UUID.fromString(order.getId()), "Teste", admin);

		verify(couponService).decrementUsage(eq("WELCOME10"), eq(UUID.fromString(orderUserId)));
		assertEquals(OrderStatus.CANCELED, order.getStatus());
	}

	@Test
	@DisplayName("cancelOrder: PENDING com cupom NÃO libera o uso (incrementUsage nunca chegou a rodar)")
	void cancelOrder_WhenPendingWithCoupon_DoesNotDecrement() {
		Order order = Order.builder().id(UUID.randomUUID().toString()).customerName("C").customerEmail("E")
				.status(OrderStatus.PENDING).userId(UUID.randomUUID().toString()).couponCode("WELCOME10")
				.items(new ArrayList<>()).build();
		when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
		when(orderRepository.save(any())).thenAnswer(i -> i.getArgument(0));

		UserPrincipal admin = UserPrincipal.create("admin-2", "Admin", "admin@atelie.com", null,
				List.of(new SimpleGrantedAuthority("ROLE_ADMIN")), false);

		orderService.cancelOrder(UUID.fromString(order.getId()), "Sem pagamento", admin);

		verify(couponService, never()).decrementUsage(anyString(), any());
		verify(paymentService, never()).refundPayment(any(), any());
	}

	@Test
	@DisplayName("cancelOrder: PAID sem cupom não chama decrementUsage")
	void cancelOrder_WhenPaidWithoutCoupon_DoesNotDecrement() {
		Order order = Order.builder().id(UUID.randomUUID().toString()).customerName("C").customerEmail("E")
				.status(OrderStatus.PAID).userId(UUID.randomUUID().toString()).paymentIdExternal("PAY-123")
				.totalAmount(BigDecimal.TEN).items(new ArrayList<>()).build();
		when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
		TransactionResult refundResult = TransactionResult.builder().error(false).status("refunded")
				.rawPayload(Map.of("refund_id", "REF-2")).build();
		when(paymentService.refundPayment(any(), any())).thenReturn(refundResult);
		when(orderRepository.save(any())).thenAnswer(i -> i.getArgument(0));

		UserPrincipal admin = UserPrincipal.create("admin-3", "Admin", "admin@atelie.com", null,
				List.of(new SimpleGrantedAuthority("ROLE_ADMIN")), false);

		orderService.cancelOrder(UUID.fromString(order.getId()), "Sem cupom", admin);

		verify(couponService, never()).decrementUsage(anyString(), any());
	}

	@Test
	@DisplayName("cancelOrder: PAID com couponCode em branco não chama decrementUsage")
	void cancelOrder_WhenPaidWithBlankCoupon_DoesNotDecrement() {
		Order order = Order.builder().id(UUID.randomUUID().toString()).customerName("C").customerEmail("E")
				.status(OrderStatus.PAID).userId(UUID.randomUUID().toString()).paymentIdExternal("PAY-123")
				.totalAmount(BigDecimal.TEN).couponCode("  ").items(new ArrayList<>()).build();
		when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
		TransactionResult refundResult = TransactionResult.builder().error(false).status("refunded")
				.rawPayload(Map.of("refund_id", "REF-3")).build();
		when(paymentService.refundPayment(any(), any())).thenReturn(refundResult);
		when(orderRepository.save(any())).thenAnswer(i -> i.getArgument(0));

		UserPrincipal admin = UserPrincipal.create("admin-4", "Admin", "admin@atelie.com", null,
				List.of(new SimpleGrantedAuthority("ROLE_ADMIN")), false);

		orderService.cancelOrder(UUID.fromString(order.getId()), "Cupom em branco", admin);

		verify(couponService, never()).decrementUsage(anyString(), any());
	}

	private Order createMockOrder(OrderStatus status, String name, String email) {
		return Order.builder().id(UUID.randomUUID().toString()).customerName(name).customerEmail(email).status(status)
				.userId(UUID.randomUUID().toString()).paymentIdExternal("PAY-123").items(new ArrayList<>()).build();
	}
}
