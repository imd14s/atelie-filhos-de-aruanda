package com.atelie.ecommerce.application.service.order;

import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.application.service.fiscal.InvoiceService;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.application.service.notification.StaffNotificationService;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.application.service.shipping.ShippingService;
import com.atelie.ecommerce.domain.common.validation.SecurityValidator;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.catalog.repository.ProductRepository;
import com.atelie.ecommerce.domain.catalog.repository.ProductVariantRepository;
import com.atelie.ecommerce.domain.inventory.MovementType;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationType;
import com.atelie.ecommerce.domain.order.dto.CreateOrderRequest;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderItem;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.domain.payment.model.TransactionResult;
import com.atelie.ecommerce.domain.shipping.model.ShippingOptionVO;
import com.atelie.ecommerce.domain.shipping.model.ShippingQuoteVO;
import com.atelie.ecommerce.domain.marketing.dto.EmailContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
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
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderServiceDDTTest {

    private static final String ADMIN_ID = "00000000-0000-0000-0000-000000000001";
    private static final String USER_ID = "00000000-0000-0000-0000-000000000002";
    private static final String OTHER_USER_ID = "00000000-0000-0000-0000-000000000003";

    @Mock private OrderRepository orderRepository;
    @Mock private UserRepository userRepository;
    @Mock private ProductRepository productRepository;
    @Mock private ProductVariantRepository variantRepository;
    @Mock private InventoryService inventoryService;
    @Mock private AuditService auditService;
    @Mock private CommunicationService communicationService;
    @Mock private InvoiceService invoiceService;
    @Mock private ShippingAutomationService shippingAutomationService;
    @Mock private PaymentService paymentService;
    @Mock private CouponService couponService;
    @Mock private StaffNotificationService staffNotificationService;
    @Mock private ShippingService shippingService;
    @Mock private SecurityValidator securityValidator;

    @InjectMocks
    private OrderService orderService;

    private UUID productId;
    private UUID variantId;
    private Product product;
    private ProductVariant variant;

    record OrderScenario(
            String id,
            String description,
            String method,
            String category,
            boolean shouldFail,
            String expectedError,
            OrderStatus orderStatus,
            String userId,
            boolean isAdmin,
            Map<String, Object> inputData
    ) {}

    static Stream<OrderScenario> orderServiceScenarios() {
        return Stream.of(
                new OrderScenario("C01", "[CF] Create order with single item successfully", "createOrder", "CF", false, null, null, null, false, Map.of("quantity", 1)),
                new OrderScenario("C03", "[CF] Create order with valid coupon", "createOrder", "CF", false, null, null, null, false, Map.of("quantity", 2, "couponCode", "DESC10")),
                new OrderScenario("C12", "[FE] Create order with insufficient stock", "createOrder", "FE", true, "Estoque insuficiente", null, null, false, Map.of("quantity", 100)),
                new OrderScenario("C18", "[SI] Create order with XSS in customer name", "createOrder", "SI", true, "XSS", null, null, false, Map.of("quantity", 1, "xssName", true)),
                new OrderScenario("A01", "[CF] Approve pending order successfully", "approveOrder", "CF", false, null, OrderStatus.PENDING, ADMIN_ID, true, Map.of("hasEmail", true)),
                new OrderScenario("S01", "[CF] Mark PAID order as shipped successfully", "markAsShipped", "CF", false, null, OrderStatus.PAID, ADMIN_ID, true, Map.of("hasEmail", true)),
                new OrderScenario("S04", "[FE] Mark non-PAID order as shipped", "markAsShipped", "FE", true, "precisa estar PAGO", OrderStatus.PENDING, ADMIN_ID, true, Map.of()),
                new OrderScenario("D01", "[CF] Mark order as delivered by admin", "markAsDelivered", "CF", false, null, OrderStatus.SHIPPED, ADMIN_ID, true, Map.of()),
                new OrderScenario("D02", "[CF] Mark order as delivered by owner", "markAsDelivered", "CF", false, null, OrderStatus.SHIPPED, USER_ID, false, Map.of()),
                new OrderScenario("D04", "[SA] Mark as delivered by non-owner non-admin", "markAsDelivered", "SA", true, "permissão", OrderStatus.SHIPPED, OTHER_USER_ID, false, Map.of()),
                new OrderScenario("X01", "[CF] Cancel PENDING order by admin", "cancelOrder", "CF", false, null, OrderStatus.PENDING, ADMIN_ID, true, Map.of()),
                new OrderScenario("X07", "[SA] Cancel order by non-owner non-admin", "cancelOrder", "SA", true, "permissão", OrderStatus.PENDING, OTHER_USER_ID, false, Map.of()),
                new OrderScenario("R01", "[CF] Refund PAID order successfully", "refundOrder", "CF", false, null, OrderStatus.PAID, ADMIN_ID, true, Map.of()),
                new OrderScenario("R08", "[FI] Refund failure (Service error)", "refundOrder", "FI", true, "Falha ao processar estorno", OrderStatus.PAID, ADMIN_ID, true, Map.of("refundFail", true)),
                new OrderScenario("G01", "[CF] Admin gets any order by ID", "getOrderById", "CF", false, null, OrderStatus.PENDING, ADMIN_ID, true, Map.of()),
                new OrderScenario("G03", "[SA] Non-owner non-admin cannot get order", "getOrderById", "SA", true, "permissão", OrderStatus.PENDING, OTHER_USER_ID, false, Map.of()),
                new OrderScenario("U01", "[CF] Admin gets any user's orders", "getUserOrders", "CF", false, null, OrderStatus.PENDING, ADMIN_ID, true, Map.of()),
                new OrderScenario("U03", "[SA] Non-owner non-admin cannot get user orders", "getUserOrders", "SA", true, "permissão", OrderStatus.PENDING, OTHER_USER_ID, false, Map.of())
        );
    }

    @BeforeEach
    void setUp() {
        productId = UUID.randomUUID();
        variantId = UUID.randomUUID();
        product = Product.builder().id(productId).name("Product").active(true).price(new BigDecimal("100.00")).build();
        variant = ProductVariant.builder().id(variantId).sku("SKU-1").price(new BigDecimal("90.00")).stockQuantity(10).build();

        lenient().doNothing().when(securityValidator).validateField(anyString(), anyString(), anyBoolean(), anyBoolean(), anyBoolean());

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
                case "markAsDelivered" -> testMarkAsDelivered(scenario);
                case "cancelOrder" -> testCancelOrder(scenario);
                case "refundOrder" -> testRefundOrder(scenario);
                case "getOrderById" -> testGetOrderById(scenario);
                case "getUserOrders" -> testGetUserOrders(scenario);
                default -> fail("Unknown method: " + scenario.method());
            }
            if (scenario.shouldFail()) fail("Should have failed: " + scenario.description());
        } catch (Exception e) {
            if (!scenario.shouldFail()) fail("Should not have failed: " + scenario.description() + " -> " + e.getMessage());
            if (scenario.expectedError() != null) {
                assertTrue(e.getMessage().toLowerCase().contains(scenario.expectedError().toLowerCase()),
                        "Expected: " + scenario.expectedError() + " but got: " + e.getMessage());
            }
        }
    }

    private void testCreateOrder(OrderScenario scenario) {
        Map<String, Object> data = scenario.inputData();
        int qty = data.containsKey("quantity") ? (int) data.get("quantity") : 1;
        CreateOrderRequest request = CreateOrderRequest.create("WEB", "EXT-1", "Client", "client@test.com", List.of(new CreateOrderRequest.OrderItem(productId, variantId, qty)), "Rua", "1", null, "Bairro", "Cidade", "ST", "1", BigDecimal.ZERO, null, null, "PIX", BigDecimal.ZERO, (String) data.get("couponCode"), null, null, null, null, "1", "1", 1);
        if (scenario.category().equals("SI")) doThrow(new RuntimeException(scenario.expectedError())).when(securityValidator).validateField(anyString(), anyString(), anyBoolean(), anyBoolean(), anyBoolean());
        
        if (data.get("couponCode") != null) {
            lenient().when(couponService.validate(anyString(), any(), any(), any()))
                .thenReturn(CouponValidationResult.valid(null, BigDecimal.TEN));
        }

        UserPrincipal principal = createUserPrincipal(scenario);
        Order result = orderService.createOrder(request, principal);
        assertNotNull(result);
    }

    private void testApproveOrder(OrderScenario scenario) {
        Order order = createTestOrder(scenario);
        Optional<Order> opt = Boolean.TRUE.equals(scenario.inputData().get("missingOrder")) ? Optional.empty() : Optional.of(order);
        when(orderRepository.findById(anyString())).thenReturn(opt);
        UserPrincipal principal = createUserPrincipal(scenario);
        orderService.approveOrder(UUID.fromString(order.getId()), principal);
        assertEquals(OrderStatus.PAID, order.getStatus());
        if (Boolean.TRUE.equals(scenario.inputData().get("hasEmail"))) verify(communicationService, atLeastOnce()).sendAutomation(any(), anyString(), any(EmailContext.class));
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
        if (scenario.category().equals("SA")) order.setUserId("OWNER-ID");
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
        UserPrincipal principal = createUserPrincipal(scenario);
        orderService.markAsDelivered(UUID.fromString(order.getId()), principal);
        assertEquals(OrderStatus.DELIVERED, order.getStatus());
    }

    private void testCancelOrder(OrderScenario scenario) {
        Order order = createTestOrder(scenario);
        if (scenario.category().equals("SA")) order.setUserId("OWNER-ID");
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
        UserPrincipal principal = createUserPrincipal(scenario);
        orderService.cancelOrder(UUID.fromString(order.getId()), "Reason", principal);
        assertEquals(OrderStatus.CANCELED, order.getStatus());
    }

    private void testRefundOrder(OrderScenario scenario) {
        Order order = createTestOrder(scenario);
        order.setPaymentIdExternal("PAY-1");
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
        TransactionResult tr = Boolean.TRUE.equals(scenario.inputData().get("refundFail")) ? TransactionResult.builder().error(true).errorMessage("Error").build() : TransactionResult.builder().error(false).rawPayload(Map.of("refund_id", "REF-1")).build();
        when(paymentService.refundPayment(anyString(), any())).thenReturn(tr);
        UserPrincipal principal = createUserPrincipal(scenario);
        Order result = orderService.refundOrder(UUID.fromString(order.getId()), principal);
        assertEquals(OrderStatus.CANCELED, result.getStatus());
    }

    private void testGetOrderById(OrderScenario scenario) {
        Order order = createTestOrder(scenario);
        if (scenario.category().equals("SA")) order.setUserId("OWNER-ID");
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
        UserPrincipal principal = createUserPrincipal(scenario);
        Order result = orderService.getOrderById(UUID.fromString(order.getId()), principal);
        assertNotNull(result);
    }

    private void testGetUserOrders(OrderScenario scenario) {
        Order order = createTestOrder(scenario);
        if (scenario.category().equals("SA")) order.setUserId("OWNER-ID");
        when(orderRepository.findByUserId(anyString(), any())).thenReturn(new PageImpl<>(List.of(order)));
        UserPrincipal principal = createUserPrincipal(scenario);
        Page<Order> result = orderService.getUserOrders(UUID.fromString(USER_ID), PageRequest.of(0, 10), principal);
        assertNotNull(result);
    }

    private Order createTestOrder(OrderScenario scenario) {
        return Order.builder().id(UUID.randomUUID().toString()).userId(scenario.userId() != null ? scenario.userId() : USER_ID).status(scenario.orderStatus() != null ? scenario.orderStatus() : OrderStatus.PENDING).customerEmail("client@test.com").customerName("Client").totalAmount(new BigDecimal("100.00")).items(new ArrayList<>()).build();
    }

    private UserPrincipal createUserPrincipal(OrderScenario scenario) {
        String uid = scenario.userId() != null ? scenario.userId() : USER_ID;
        List<SimpleGrantedAuthority> auths = scenario.isAdmin() ? List.of(new SimpleGrantedAuthority("ROLE_ADMIN")) : List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER"));
        return UserPrincipal.create(uid, "User", "u@test.com", "pass", auths, false);
    }
}
