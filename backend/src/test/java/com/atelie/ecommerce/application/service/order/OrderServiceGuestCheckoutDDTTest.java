package com.atelie.ecommerce.application.service.order;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.catalog.repository.ProductRepository;
import com.atelie.ecommerce.domain.catalog.repository.ProductVariantRepository;
import com.atelie.ecommerce.domain.order.dto.CreateOrderRequest;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;

/**
 * DDT — guest checkout order identity (C01/C03/C04/C06 of the task).
 *
 * A visitor buys without an account. The order identity rule:
 *   - checkout e-mail matches an ACTIVE + VERIFIED account → order is born
 *     linked to that account id (verification by id, e-mail only for lookup);
 *   - e-mail matches a pending/inactive account, or no account at all →
 *     order stays guest (user_id NULL), linked only by e-mail;
 *   - multiple guest orders with the same e-mail are independent purchases
 *     and MUST all succeed (no duplicate/unique error).
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderServiceGuestCheckoutDDTTest {

	@Mock
	private OrderRepository orderRepository;
	@Mock
	private UserRepository userRepository;
	@Mock
	private ProductRepository productRepository;
	@Mock
	private ProductVariantRepository variantRepository;
	@Mock
	private com.atelie.ecommerce.application.service.inventory.InventoryService inventoryService;
	@Mock
	private com.atelie.ecommerce.application.service.audit.AuditService auditService;
	@Mock
	private com.atelie.ecommerce.application.service.marketing.CommunicationService communicationService;
	@Mock
	private com.atelie.ecommerce.application.service.fiscal.InvoiceService invoiceService;
	@Mock
	private ShippingAutomationService shippingAutomationService;
	@Mock
	private com.atelie.ecommerce.application.service.payment.PaymentService paymentService;
	@Mock
	private com.atelie.ecommerce.application.service.marketing.CouponService couponService;
	@Mock
	private com.atelie.ecommerce.application.service.notification.StaffNotificationService staffNotificationService;
	@Mock
	private com.atelie.ecommerce.application.service.shipping.ShippingService shippingService;
	@Mock
	private com.atelie.ecommerce.domain.common.validation.SecurityValidator securityValidator;
	@Mock
	private com.atelie.ecommerce.infrastructure.persistence.order.OrderStatusHistoryRepository orderStatusHistoryRepository;
	@Mock
	private com.atelie.ecommerce.application.service.affiliate.AffiliateCommissionService commissionService;
	@Mock
	private com.atelie.ecommerce.application.service.affiliate.AffiliateCouponService affiliateCouponService;
	@Mock
	private com.atelie.ecommerce.application.service.affiliate.AffiliateService affiliateService;

	@InjectMocks
	private OrderService orderService;

	private static final UUID ACCOUNT_ID = UUID.randomUUID();
	private static final String GUEST_EMAIL = "visitante@aruanda.com";
	private static final UUID PRODUCT_ID = UUID.randomUUID();
	private static final UUID VARIANT_ID = UUID.randomUUID();

	/** Builds an active-looking product/variant pair and repository stubs. */
	private void givenCatalog() {
		Product product = Product.builder().id(PRODUCT_ID).title("Saia").active(true).build();
		ProductVariant variant = ProductVariant.builder().id(VARIANT_ID).productId(PRODUCT_ID)
				.price(BigDecimal.TEN).stock(10).active(true).build();
		when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
		when(variantRepository.findById(VARIANT_ID)).thenReturn(Optional.of(variant));
		when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));
	}

	/** Builds a storefront checkout request with no account attached. */
	private CreateOrderRequest guestRequest(String email) {
		return CreateOrderRequest.create("STOREFRONT", "EXT-" + UUID.randomUUID(), "Visitante", email,
				List.of(new CreateOrderRequest.OrderItem(PRODUCT_ID, VARIANT_ID, 1)), "Rua", "1",
				null, "Bairro", "Cidade", "ST", "00000-000", BigDecimal.ZERO, null, null, null, "pix",
				BigDecimal.ZERO, null, null, null, null, null, null, null, 1);
	}

	/** Builds the account returned by the e-mail lookup. */
	private User account(Boolean active, Boolean emailVerified) {
		return User.builder().id(ACCOUNT_ID).name("Conta").email(GUEST_EMAIL).role(Role.CUSTOMER)
				.active(active).emailVerified(emailVerified).build();
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("identityScenarios")
	@DisplayName("[C03/C04] Identidade do pedido de visitante: id quando conta ativa, e-mail quando não")
	void createOrder_GuestOrder_IdentityByActiveAccount(String description, Boolean active, Boolean emailVerified,
			String expectedUserId) {
		givenCatalog();
		if (active != null) {
			when(userRepository.findByEmail(GUEST_EMAIL)).thenReturn(Optional.of(account(active, emailVerified)));
		}

		Order order = orderService.createOrder(guestRequest(GUEST_EMAIL), null);

		assertEquals(expectedUserId, order.getUserId(), description);
		assertEquals(GUEST_EMAIL, order.getCustomerEmail());
	}

	private static Stream<Arguments> identityScenarios() {
		return Stream.of(
				// e-mail belongs to an active, verified account: link by id
				Arguments.of("e-mail de conta ativa e verificada → pedido vinculado por id", true, true,
						ACCOUNT_ID.toString()),
				// pending account (not verified yet): stays guest
				Arguments.of("e-mail de conta pendente de verificação → pedido guest", false, false, null),
				// inactive account: stays guest
				Arguments.of("e-mail de conta inativa → pedido guest", false, true, null),
				// verified but not active: stays guest
				Arguments.of("e-mail de conta verificada porém inativa → pedido guest", null, true, null));
	}

	@Test
	@DisplayName("[C04b] E-mail sem conta nenhuma → pedido guest puro (vinculado só por e-mail)")
	void createOrder_UnknownEmail_GuestOrderWithoutUser() {
		givenCatalog();
		when(userRepository.findByEmail(GUEST_EMAIL)).thenReturn(Optional.empty());

		Order order = orderService.createOrder(guestRequest(GUEST_EMAIL), null);

		assertNull(order.getUserId());
		assertEquals(GUEST_EMAIL, order.getCustomerEmail());
	}

	@Test
	@DisplayName("[C06] Duas compras guest com o MESMO e-mail → as duas são criadas, sem erro")
	void createOrder_TwoGuestPurchasesWithSameEmail_BothSucceed() {
		givenCatalog();
		when(userRepository.findByEmail(GUEST_EMAIL)).thenReturn(Optional.empty());

		Order first = orderService.createOrder(guestRequest(GUEST_EMAIL), null);
		Order second = orderService.createOrder(guestRequest(GUEST_EMAIL), null);

		assertNotNull(first);
		assertNotNull(second);
		assertNotEquals(first.getId(), second.getId());
		assertNull(first.getUserId());
		assertNull(second.getUserId());
		assertEquals(GUEST_EMAIL, first.getCustomerEmail());
		assertEquals(GUEST_EMAIL, second.getCustomerEmail());
	}

	@Test
	@DisplayName("[C05] Usuário logado NUNCA é re-vinculado por e-mail (id da sessão prevalece)")
	void createOrder_LoggedUser_UsesSessionIdNotEmail() {
		givenCatalog();
		// an active account exists with the same e-mail but with a DIFFERENT id
		when(userRepository.findByEmail(GUEST_EMAIL)).thenReturn(Optional.of(account(true, true)));

		UserPrincipal principal = UserPrincipal.create(ACCOUNT_ID.toString(), "Cliente", "outro@test.com", null,
				List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_CUSTOMER")),
				true);

		Order order = orderService.createOrder(guestRequest("outro@test.com"), principal);

		assertEquals(ACCOUNT_ID.toString(), order.getUserId());
		verify(userRepository, never()).findByEmail(anyString());
	}

	@Test
	@DisplayName("[C07] Aprovação de pedido guest registra o uso do cupom POR E-MAIL (sem usuário)")
	void approveOrder_GuestOrder_RegistersCouponUsageByEmail() {
		String couponCode = "PUBLIC10";
		UUID orderId = UUID.randomUUID();
		Order order = Order.builder().id(orderId.toString()).customerName("Visitante").customerEmail(GUEST_EMAIL)
				.status(OrderStatus.PENDING).couponCode(couponCode).totalAmount(BigDecimal.valueOf(100))
				.shippingCost(BigDecimal.ZERO).items(List.of()).build();
		when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order));
		when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

		orderService.approveOrder(orderId, null);

		// Guest: userId null and the checkout e-mail is the usage identity.
		verify(couponService).incrementUsage(eq(couponCode), isNull(), eq(orderId), eq(GUEST_EMAIL));
	}

	@Test
	@DisplayName("[C08] Cancelamento de pedido guest PAGO libera o uso do cupom registrado por e-mail")
	void cancelOrder_GuestPaidOrder_ReleasesCouponUsageByEmail() {
		String couponCode = "PUBLIC10";
		UUID orderId = UUID.randomUUID();
		Order order = Order.builder().id(orderId.toString()).customerName("Visitante").customerEmail(GUEST_EMAIL)
				.status(OrderStatus.PAID).paymentIdExternal("PAY-GUEST").couponCode(couponCode)
				.totalAmount(BigDecimal.TEN).items(new java.util.ArrayList<>()).build();
		when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
		when(paymentService.refundPayment(any(), any())).thenReturn(com.atelie.ecommerce.domain.payment.model
				.TransactionResult.builder().error(false).status("refunded")
				.rawPayload(java.util.Map.of("refund_id", "REF-GUEST")).build());
		when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

		UserPrincipal admin = UserPrincipal.create("admin-guest", "Admin", "admin@aruanda.com", null,
				List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_ADMIN")), false);

		orderService.cancelOrder(orderId, "cliente pediu", admin);

		// Guest: release by checkout e-mail (no account path).
		verify(couponService).decrementUsage(eq(couponCode), isNull(), eq(GUEST_EMAIL));
		assertEquals(OrderStatus.CANCELED, order.getStatus());
	}
}
