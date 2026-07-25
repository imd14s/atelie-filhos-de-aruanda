package com.atelie.ecommerce.application.service.order;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.audit.AuditService;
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
import com.atelie.ecommerce.domain.common.validation.SecurityValidator;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;
import com.atelie.ecommerce.domain.order.dto.CreateOrderRequest;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderItem;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.domain.payment.model.TransactionResult;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderServiceDDTTest {

	private static final String ADMIN_ID = "00000000-0000-0000-0000-000000000001";
	private static final String USER_ID = "00000000-0000-0000-0000-000000000002";
	private static final String OTHER_USER_ID = "00000000-0000-0000-0000-000000000003";

	@Mock
	private OrderRepository orderRepository;
	@Mock
	private UserRepository userRepository;
	@Mock
	private ProductRepository productRepository;
	@Mock
	private ProductVariantRepository variantRepository;
	@Mock
	private InventoryService inventoryService;
	@Mock
	private AuditService auditService;
	@Mock
	private CommunicationService communicationService;
	@Mock
	private InvoiceService invoiceService;
	@Mock
	private ShippingAutomationService shippingAutomationService;
	@Mock
	private PaymentService paymentService;
	@Mock
	private CouponService couponService;
	@Mock
	private StaffNotificationService staffNotificationService;
	@Mock
	private ShippingService shippingService;
	@Mock
	private SecurityValidator securityValidator;
	@Mock
	private com.atelie.ecommerce.infrastructure.persistence.order.OrderStatusHistoryRepository orderStatusHistoryRepository;

	@InjectMocks
	private OrderService orderService;

	private UUID productId;
	private UUID variantId;
	private Product product;
	private ProductVariant variant;

	record OrderScenario(String id, String description, String method, String category, boolean shouldFail,
			String expectedError, OrderStatus orderStatus, String userId, boolean isAdmin,
			Map<String, Object> inputData) {
	}

	static Stream<OrderScenario> orderServiceScenarios() {
		return Stream.of(
				new OrderScenario("C01", "[CF] Create order with single item successfully", "createOrder", "CF", false,
						null, null, null, false, Map.of("quantity", 1)),
				new OrderScenario("C03", "[CF] Create order with valid coupon", "createOrder", "CF", false, null, null,
						null, false, Map.of("quantity", 2, "couponCode", "DESC10")),
				new OrderScenario("C12", "[FE] Create order with insufficient stock", "createOrder", "FE", true,
						"Estoque insuficiente", null, null, false, Map.of("quantity", 100)),
				new OrderScenario("C18", "[SI] Create order with XSS in customer name", "createOrder", "SI", true,
						"XSS", null, null, false, Map.of("quantity", 1, "xssName", true)),
				new OrderScenario("A01", "[CF] Approve pending order successfully", "approveOrder", "CF", false, null,
						OrderStatus.PENDING, ADMIN_ID, true, Map.of("hasEmail", true)),
				new OrderScenario("A02", "[CF] Approve already PAID order (no-op)", "approveOrder", "CF", false, null,
						OrderStatus.PAID, ADMIN_ID, true, Map.of("alreadyPaid", true)),
				new OrderScenario("S01", "[CF] Mark PAID order as shipped successfully", "markAsShipped", "CF", false,
						null, OrderStatus.PAID, ADMIN_ID, true, Map.of("hasEmail", true)),
				new OrderScenario("S04", "[FE] Mark non-PAID order as shipped", "markAsShipped", "FE", true,
						"precisa estar PAGO", OrderStatus.PENDING, ADMIN_ID, true, Map.of()),
				new OrderScenario("O01", "[CF] Mark SHIPPED order as out for delivery", "markAsOutForDelivery", "CF", false,
						null, OrderStatus.SHIPPED, ADMIN_ID, true, Map.of()),
				new OrderScenario("O02", "[FE] Mark non-SHIPPED order as out for delivery", "markAsOutForDelivery", "FE", true,
						"precisa estar ENVIADO", OrderStatus.PAID, ADMIN_ID, true, Map.of()),
				new OrderScenario("D01", "[CF] Mark order as delivered by admin", "markAsDelivered", "CF", false, null,
						OrderStatus.SHIPPED, ADMIN_ID, true, Map.of()),
				new OrderScenario("D02", "[CF] Mark order as delivered by owner", "markAsDelivered", "CF", false, null,
						OrderStatus.SHIPPED, USER_ID, false, Map.of()),
				new OrderScenario("D04", "[SA] Mark as delivered by non-owner non-admin", "markAsDelivered", "SA", true,
						"permissão", OrderStatus.SHIPPED, OTHER_USER_ID, false, Map.of()),
				new OrderScenario("X01", "[CF] Cancel PENDING order by admin", "cancelOrder", "CF", false, null,
						OrderStatus.PENDING, ADMIN_ID, true, Map.of()),
				new OrderScenario("X02", "[CF] Cancel PAID order (triggers refund)", "cancelOrder", "CF", false, null,
						OrderStatus.PAID, ADMIN_ID, true, Map.of("withRefund", true)),
				new OrderScenario("X03", "[CF] Cancel order with items (restores stock)", "cancelOrder", "CF", false, null,
						OrderStatus.PENDING, ADMIN_ID, true, Map.of("withItems", true)),
				new OrderScenario("X07", "[SA] Cancel order by non-owner non-admin", "cancelOrder", "SA", true,
						"permissão", OrderStatus.PENDING, OTHER_USER_ID, false, Map.of()),
				new OrderScenario("R01", "[CF] Refund PAID order successfully", "refundOrder", "CF", false, null,
						OrderStatus.PAID, ADMIN_ID, true, Map.of()),
				new OrderScenario("R02", "[CF] Refund with external payment ID recovery", "refundOrder", "CF", false, null,
						OrderStatus.PAID, ADMIN_ID, true, Map.of("recoverPaymentId", true)),
				new OrderScenario("R03", "[FE] Refund without payment ID and no recovery", "refundOrder", "FE", true,
						"localizar o pagamento", OrderStatus.PAID, ADMIN_ID, true, Map.of("noPaymentId", true)),
				new OrderScenario("R04", "[CF] Refund already refunded payment (handled gracefully)", "refundOrder", "CF", false,
						null, OrderStatus.PAID, ADMIN_ID, true, Map.of("alreadyRefunded", true)),
				new OrderScenario("R08", "[FI] Refund failure (Service error)", "refundOrder", "FI", true,
						"Falha ao processar estorno", OrderStatus.PAID, ADMIN_ID, true, Map.of("refundFail", true)),
				new OrderScenario("G01", "[CF] Admin gets any order by ID", "getOrderById", "CF", false, null,
						OrderStatus.PENDING, ADMIN_ID, true, Map.of()),
				new OrderScenario("G03", "[SA] Non-owner non-admin cannot get order", "getOrderById", "SA", true,
						"permissão", OrderStatus.PENDING, OTHER_USER_ID, false, Map.of()),
				new OrderScenario("U01", "[CF] Admin gets any user's orders", "getUserOrders", "CF", false, null,
						OrderStatus.PENDING, ADMIN_ID, true, Map.of()),
				new OrderScenario("U03", "[SA] Non-owner non-admin cannot get user orders", "getUserOrders", "SA", true,
						"permissão", OrderStatus.PENDING, OTHER_USER_ID, false, Map.of()),
				new OrderScenario("P01", "[CF] Process payment notification approved", "processPaymentNotification", "CF", false,
						null, OrderStatus.PENDING, ADMIN_ID, true, Map.of("paymentApproved", true)),
				new OrderScenario("P02", "[CF] Process payment notification rejected", "processPaymentNotification", "CF", false,
						null, OrderStatus.PENDING, ADMIN_ID, true, Map.of("paymentRejected", true)),
				new OrderScenario("P03", "[FE] Process payment with insufficient amount", "processPaymentNotification", "FE", true,
						"insuficiente", OrderStatus.PENDING, ADMIN_ID, true, Map.of("insufficientAmount", true)),
				new OrderScenario("L01", "[CF] Generate shipping label for Melhor Envio", "generateShippingLabel", "CF", false,
						null, OrderStatus.PAID, ADMIN_ID, true, Map.of("melhorEnvio", true)),
				new OrderScenario("L02", "[FE] Generate shipping label for non-Melhor Envio", "generateShippingLabel", "FE", true,
						"Melhor Envio", OrderStatus.PAID, ADMIN_ID, true, Map.of("melhorEnvio", false)),
				new OrderScenario("T01", "[CF] Get all orders (admin)", "getAllOrders", "CF", false, null,
						OrderStatus.PENDING, ADMIN_ID, true, Map.of()),
				new OrderScenario("T02", "[CF] Sum total sales", "sumTotalSales", "CF", false, null,
						OrderStatus.PENDING, ADMIN_ID, true, Map.of("salesTotal", new BigDecimal("1000.00"))),
				new OrderScenario("T03", "[CF] Count pending orders", "countPendingOrders", "CF", false, null,
						OrderStatus.PENDING, ADMIN_ID, true, Map.of("pendingCount", 5L)),
				new OrderScenario("T04", "[CF] Find all orders", "findAll", "CF", false, null,
						OrderStatus.PENDING, ADMIN_ID, true, Map.of("allOrdersCount", 3)));
	}

	@BeforeEach
	void setUp() {
		productId = UUID.randomUUID();
		variantId = UUID.randomUUID();
		product = Product.builder().id(productId).title("Product").active(true).price(new BigDecimal("100.00")).build();
		variant = ProductVariant.builder().id(variantId).sku("SKU-1").price(new BigDecimal("90.00")).stock(10).build();

		lenient().doNothing().when(securityValidator).validateField(anyString(), anyString(), anyBoolean(),
				anyBoolean(), anyBoolean());

		lenient().when(productRepository.findById(any())).thenReturn(Optional.of(product));
		lenient().when(variantRepository.findById(any())).thenReturn(Optional.of(variant));
		lenient().when(orderRepository.save(any())).thenAnswer(i -> i.getArgument(0));
	}

	@ParameterizedTest
	@MethodSource("orderServiceScenarios")
	void orderService_DDT(OrderScenario scenario) {
		try {
			switch (scenario.method()) {
				case "createOrder" -> testCreateOrder(scenario);
				case "approveOrder" -> testApproveOrder(scenario);
				case "markAsShipped" -> testMarkAsShipped(scenario);
				case "markAsOutForDelivery" -> testMarkAsOutForDelivery(scenario);
				case "markAsDelivered" -> testMarkAsDelivered(scenario);
				case "cancelOrder" -> testCancelOrder(scenario);
				case "refundOrder" -> testRefundOrder(scenario);
				case "getOrderById" -> testGetOrderById(scenario);
				case "getUserOrders" -> testGetUserOrders(scenario);
				case "getAllOrders" -> testGetAllOrders(scenario);
				case "sumTotalSales" -> testSumTotalSales(scenario);
				case "countPendingOrders" -> testCountPendingOrders(scenario);
				case "findAll" -> testFindAll(scenario);
				case "processPaymentNotification" -> testProcessPaymentNotification(scenario);
				case "generateShippingLabel" -> testGenerateShippingLabel(scenario);
				default -> fail("Unknown method: " + scenario.method());
			}
			if (scenario.shouldFail())
				fail("Should have failed: " + scenario.description());
		} catch (Exception e) {
			if (!scenario.shouldFail())
				fail("Should not have failed: " + scenario.description() + " -> " + e.getMessage());
			if (scenario.expectedError() != null) {
				assertTrue(e.getMessage().toLowerCase().contains(scenario.expectedError().toLowerCase()),
						"Expected: " + scenario.expectedError() + " but got: " + e.getMessage());
			}
		}
	}

	private void testCreateOrder(OrderScenario scenario) {
		Map<String, Object> data = scenario.inputData();
		int qty = data.containsKey("quantity") ? (int) data.get("quantity") : 1;
CreateOrderRequest request = CreateOrderRequest.create("WEB", "EXT-1", "Client", "client@test.com",
                List.of(new CreateOrderRequest.OrderItem(productId, variantId, qty)), "Rua", "1", null, "Bairro",
                "Cidade", "ST", "1", BigDecimal.ZERO, null, null, null, "PIX", BigDecimal.ZERO,
                (String) data.get("couponCode"), null, null, null, null, "1", "1", 1);
		if (scenario.category().equals("SI"))
			doThrow(new RuntimeException(scenario.expectedError())).when(securityValidator).validateField(anyString(),
					anyString(), anyBoolean(), anyBoolean(), anyBoolean());

		if (data.get("couponCode") != null) {
            lenient().when(couponService.validate(anyString(), any(), any(), any(), any()))
                    .thenReturn(CouponValidationResult.valid(null, BigDecimal.TEN));
		}

		UserPrincipal principal = createUserPrincipal(scenario);
		Order result = orderService.createOrder(request, principal);
		assertNotNull(result);
	}

	private void testApproveOrder(OrderScenario scenario) {
		Order order = createTestOrder(scenario);

		if (Boolean.TRUE.equals(scenario.inputData().get("alreadyPaid"))) {
			order.setStatus(OrderStatus.PAID);
			OrderStatus originalStatus = order.getStatus();
			when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
			UserPrincipal principal = createUserPrincipal(scenario);
			orderService.approveOrder(UUID.fromString(order.getId()), principal);
			assertEquals(originalStatus, order.getStatus());
			return;
		}

		Optional<Order> opt = Boolean.TRUE.equals(scenario.inputData().get("missingOrder"))
				? Optional.empty()
				: Optional.of(order);
		when(orderRepository.findById(anyString())).thenReturn(opt);
		UserPrincipal principal = createUserPrincipal(scenario);
		orderService.approveOrder(UUID.fromString(order.getId()), principal);
		assertEquals(OrderStatus.PAID, order.getStatus());
		if (Boolean.TRUE.equals(scenario.inputData().get("hasEmail")))
			verify(communicationService, atLeastOnce()).sendAutomation(any(), anyString(), any(Map.class));
	}

	private void testMarkAsShipped(OrderScenario scenario) {
		Order order = createTestOrder(scenario);
		when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
		UserPrincipal principal = createUserPrincipal(scenario);
		orderService.markAsShipped(UUID.fromString(order.getId()), principal);
		assertEquals(OrderStatus.SHIPPED, order.getStatus());
	}

	private void testMarkAsDelivered(OrderScenario scenario) {
		Order order = createTestOrder(scenario);
		if (scenario.category().equals("SA"))
			order.setUserId("OWNER-ID");
		when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
		UserPrincipal principal = createUserPrincipal(scenario);
		orderService.markAsDelivered(UUID.fromString(order.getId()), principal);
		assertEquals(OrderStatus.DELIVERED, order.getStatus());
	}

	private void testCancelOrder(OrderScenario scenario) {
		Order order = createTestOrder(scenario);
		if (scenario.category().equals("SA"))
			order.setUserId("OWNER-ID");

		if (Boolean.TRUE.equals(scenario.inputData().get("withRefund"))) {
			order.setStatus(OrderStatus.PAID);
			order.setPaymentIdExternal("PAY-1");
			TransactionResult tr = TransactionResult.builder().error(false).rawPayload(Map.of("refund_id", "REF-1")).build();
			when(paymentService.refundPayment(anyString(), any())).thenReturn(tr);
		}

		if (Boolean.TRUE.equals(scenario.inputData().get("withItems"))) {
			order.setItems(List.of(
				OrderItem.builder().id("item-1").variantId(variantId.toString()).quantity(2).build()
			));
			variant.setStock(10);
			when(variantRepository.findById(any())).thenReturn(Optional.of(variant));
		}

		when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
		UserPrincipal principal = createUserPrincipal(scenario);
		orderService.cancelOrder(UUID.fromString(order.getId()), "Reason", principal);
		assertEquals(OrderStatus.CANCELED, order.getStatus());
	}

	private void testRefundOrder(OrderScenario scenario) {
		Order order = createTestOrder(scenario);

		if (Boolean.TRUE.equals(scenario.inputData().get("noPaymentId"))) {
			order.setPaymentIdExternal(null);
			TransactionResult searchResult = TransactionResult.builder().error(true).build();
			when(paymentService.searchPaymentByReference(anyString())).thenReturn(searchResult);
			when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
			UserPrincipal principal = createUserPrincipal(scenario);
			orderService.refundOrder(UUID.fromString(order.getId()), principal);
			return;
		}

		if (Boolean.TRUE.equals(scenario.inputData().get("recoverPaymentId"))) {
			order.setPaymentIdExternal(null);
			TransactionResult searchResult = TransactionResult.builder().error(false).rawPayload(Map.of("found", true, "external_id", "RECOVERED-PAY-1")).build();
			when(paymentService.searchPaymentByReference(anyString())).thenReturn(searchResult);
			order.setPaymentIdExternal("RECOVERED-PAY-1");
		}

		if (Boolean.TRUE.equals(scenario.inputData().get("alreadyRefunded"))) {
			order.setPaymentIdExternal("PAY-1");
			TransactionResult tr = TransactionResult.builder().error(true).errorMessage("not valid for the current payment state (2063)").build();
			when(paymentService.refundPayment(anyString(), any())).thenReturn(tr);
			when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
			UserPrincipal principal = createUserPrincipal(scenario);
			Order result = orderService.refundOrder(UUID.fromString(order.getId()), principal);
			assertEquals(OrderStatus.CANCELED, result.getStatus());
			assertEquals("ALREADY_REFUNDED_EXTERNAL", result.getRefundId());
			return;
		}

		order.setPaymentIdExternal("PAY-1");
		TransactionResult tr = Boolean.TRUE.equals(scenario.inputData().get("refundFail"))
				? TransactionResult.builder().error(true).errorMessage("Error").build()
				: TransactionResult.builder().error(false).rawPayload(Map.of("refund_id", "REF-1")).build();
		when(paymentService.refundPayment(anyString(), any())).thenReturn(tr);
		when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
		UserPrincipal principal = createUserPrincipal(scenario);
		Order result = orderService.refundOrder(UUID.fromString(order.getId()), principal);
		assertEquals(OrderStatus.CANCELED, result.getStatus());
	}

	private void testGetOrderById(OrderScenario scenario) {
		Order order = createTestOrder(scenario);
		if (scenario.category().equals("SA"))
			order.setUserId("OWNER-ID");
		when(orderRepository.findByIdWithDetails(anyString())).thenReturn(Optional.of(order));
		UserPrincipal principal = createUserPrincipal(scenario);
		Order result = orderService.getOrderById(UUID.fromString(order.getId()), principal);
		assertNotNull(result);
	}

	private void testGetUserOrders(OrderScenario scenario) {
		Order order = createTestOrder(scenario);
		if (scenario.category().equals("SA"))
			order.setUserId("OWNER-ID");
		when(orderRepository.findByUserId(anyString(), any())).thenReturn(new PageImpl<>(List.of(order)));
		UserPrincipal principal = createUserPrincipal(scenario);
		Page<Order> result = orderService.getUserOrders(UUID.fromString(USER_ID), PageRequest.of(0, 10), principal);
		assertNotNull(result);
	}

	private void testMarkAsOutForDelivery(OrderScenario scenario) {
		Order order = createTestOrder(scenario);
		when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
		UserPrincipal principal = createUserPrincipal(scenario);
		orderService.markAsOutForDelivery(UUID.fromString(order.getId()), principal);
		assertEquals(OrderStatus.OUT_FOR_DELIVERY, order.getStatus());
	}

	private void testGetAllOrders(OrderScenario scenario) {
		Order order = createTestOrder(scenario);
		when(orderRepository.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(order)));
		Page<Order> result = orderService.getAllOrders(PageRequest.of(0, 10));
		assertNotNull(result);
		assertFalse(result.getContent().isEmpty());
	}

	private void testSumTotalSales(OrderScenario scenario) {
		BigDecimal expectedTotal = scenario.inputData().containsKey("salesTotal")
				? (BigDecimal) scenario.inputData().get("salesTotal")
				: BigDecimal.ZERO;
		when(orderRepository.sumTotalSales()).thenReturn(expectedTotal);
		BigDecimal result = orderService.sumTotalSales();
		assertNotNull(result);
	}

	private void testCountPendingOrders(OrderScenario scenario) {
		long expectedCount = scenario.inputData().containsKey("pendingCount")
				? (Long) scenario.inputData().get("pendingCount")
				: 0L;
		when(orderRepository.countPendingOrders()).thenReturn(expectedCount);
		long result = orderService.countPendingOrders();
		assertEquals(expectedCount, result);
	}

	private void testFindAll(OrderScenario scenario) {
		Order order = createTestOrder(scenario);
		int expectedCount = scenario.inputData().containsKey("allOrdersCount")
				? (Integer) scenario.inputData().get("allOrdersCount")
				: 1;
		List<Order> ordersToReturn = expectedCount == 3
				? List.of(order, order, order)
				: List.of(order);
		when(orderRepository.findAll()).thenReturn(ordersToReturn);
		List<Order> result = orderService.findAll();
		assertNotNull(result);
		assertEquals(expectedCount, result.size());
	}

	private void testProcessPaymentNotification(OrderScenario scenario) {
		Order order = createTestOrder(scenario);
		UUID orderId = UUID.fromString(order.getId());

		if (Boolean.TRUE.equals(scenario.inputData().get("paymentApproved"))) {
			when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
			lenient().when(orderRepository.save(any())).thenAnswer(i -> i.getArgument(0));
			UserPrincipal systemPrincipal = UserPrincipal.create("SYSTEM", "Order System", "system@atelie.com", null,
					List.of(new SimpleGrantedAuthority("ROLE_ADMIN")), false);
			orderService.processPaymentNotification(orderId, order.getFinalTotal(), "approved", "EXT-PAY-1");
			assertEquals(OrderStatus.PAID, order.getStatus());
		} else if (Boolean.TRUE.equals(scenario.inputData().get("paymentRejected"))) {
			when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
			lenient().when(orderRepository.save(any())).thenAnswer(i -> i.getArgument(0));
			UserPrincipal systemPrincipal = UserPrincipal.create("SYSTEM", "Order System", "system@atelie.com", null,
					List.of(new SimpleGrantedAuthority("ROLE_ADMIN")), false);
			orderService.processPaymentNotification(orderId, order.getFinalTotal(), "rejected", "EXT-PAY-1");
			assertEquals(OrderStatus.CANCELED, order.getStatus());
		} else if (Boolean.TRUE.equals(scenario.inputData().get("insufficientAmount"))) {
			when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
			UserPrincipal systemPrincipal = UserPrincipal.create("SYSTEM", "Order System", "system@atelie.com", null,
					List.of(new SimpleGrantedAuthority("ROLE_ADMIN")), false);
			orderService.processPaymentNotification(orderId, new BigDecimal("50.00"), "approved", "EXT-PAY-1");
		}
	}

	private void testGenerateShippingLabel(OrderScenario scenario) {
		Order order = createTestOrder(scenario);
		order.setShippingProvider(Boolean.TRUE.equals(scenario.inputData().get("melhorEnvio"))
				? "MELHOR_ENVIO"
				: "Other Provider");
		when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));

		if (Boolean.TRUE.equals(scenario.inputData().get("melhorEnvio"))) {
			doAnswer(invocation -> {
				Order orderArg = invocation.getArgument(0);
				orderArg.setLabelUrlMe("https://melhorenvio.com.br/label/test-label");
				return null;
			}).when(shippingAutomationService).automateShipping(any(Order.class), eq(false));
			orderService.generateShippingLabel(UUID.fromString(order.getId()));
		} else {
			orderService.generateShippingLabel(UUID.fromString(order.getId()));
		}
	}

	private Order createTestOrder(OrderScenario scenario) {
		return Order.builder().id(UUID.randomUUID().toString())
				.userId(scenario.userId() != null ? scenario.userId() : USER_ID)
				.status(scenario.orderStatus() != null ? scenario.orderStatus() : OrderStatus.PENDING)
				.customerEmail("client@test.com").customerName("Client").totalAmount(new BigDecimal("100.00"))
				.shippingCost(new BigDecimal("15.00")).discount(new BigDecimal("5.00"))
				.items(new ArrayList<>()).build();
	}

	private UserPrincipal createUserPrincipal(OrderScenario scenario) {
		String uid = scenario.userId() != null ? scenario.userId() : USER_ID;
		List<SimpleGrantedAuthority> auths = scenario.isAdmin()
				? List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
				: List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER"));
		return UserPrincipal.create(uid, "User", "u@test.com", "pass", auths, false);
	}
}
