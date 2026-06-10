package com.atelie.ecommerce.application.service.checkout;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.application.service.fiscal.InvoiceService;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.application.service.notification.StaffNotificationService;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.order.ShippingAutomationService;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.application.service.shipping.ShippingService;
import com.atelie.ecommerce.application.service.user.UserProfileService;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.catalog.repository.ProductRepository;
import com.atelie.ecommerce.domain.catalog.repository.ProductVariantRepository;
import com.atelie.ecommerce.domain.checkout.dto.CheckoutProcessRequest;
import com.atelie.ecommerce.domain.checkout.dto.CheckoutResult;
import com.atelie.ecommerce.domain.common.validation.SecurityValidator;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.domain.payment.model.PaymentRequest;
import com.atelie.ecommerce.domain.payment.model.TransactionResult;
import com.atelie.ecommerce.domain.payment.port.PaymentGatewayPort;
import com.atelie.ecommerce.domain.shipping.model.ShippingOptionVO;
import com.atelie.ecommerce.domain.shipping.model.ShippingQuoteVO;
import com.atelie.ecommerce.infrastructure.persistence.payment.JpaSavedCardRepository;

/**
 * Integração SOCIÁVEL (sem brechas): exercita CheckoutService + OrderService +
 * PaymentService REAIS num único fluxo, mockando apenas os ports externos
 * (gateway de pagamento, repositórios, validações de borda).
 *
 * <p>Trava de ponta a ponta o que os testes isolados não garantiam juntos:
 * <ul>
 *   <li>a conta real do dinheiro (subtotal, desconto PIX, frete, finalTotal);</li>
 *   <li>os juros do cartão (paidAmount = total_paid_amount do MP) gravados na ordem
 *       JÁ na criação, com as parcelas discriminadas;</li>
 *   <li>a Zero-Trust de valor do PaymentService (request.amount == finalTotal da ordem)
 *       não dispara falso-positivo no fluxo legítimo.</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("Integração sociável: Checkout + Order + Payment (dinheiro e juros)")
class CheckoutFlowIntegrationDDTTest {

	// --- ports externos (mockados) ---
	@Mock private OrderRepository orderRepository;
	@Mock private UserRepository userRepository;
	@Mock private ProductRepository productRepository;
	@Mock private ProductVariantRepository variantRepository;
	@Mock private InventoryService inventoryService;
	@Mock private AuditService auditService;
	@Mock private CommunicationService communicationService;
	@Mock private InvoiceService invoiceService;
	@Mock private ShippingAutomationService shippingAutomationService;
	@Mock private CouponService couponService;
	@Mock private StaffNotificationService staffNotificationService;
	@Mock private ShippingService shippingService;
	@Mock private SecurityValidator securityValidator;
	@Mock private com.atelie.ecommerce.application.service.affiliate.AffiliateCommissionService affiliateCommissionService;
	@Mock private com.atelie.ecommerce.application.service.affiliate.AffiliateCouponService affiliateCouponService;
	@Mock private com.atelie.ecommerce.application.service.affiliate.AffiliateService affiliateService;
	@Mock private PaymentGatewayPort gatewayPort;
	@Mock private UserProfileService userProfileService;
	@Mock private CheckoutValidationService validationService;
	@Mock private JpaSavedCardRepository savedCardRepository;

	// --- serviços REAIS sob teste ---
	private CheckoutService checkoutService;

	private final Map<String, Order> orderStore = new HashMap<>();
	private UUID productId;
	private UUID variantId;

	@BeforeEach
	void setUp() {
		PaymentService paymentService = new PaymentService(gatewayPort, orderRepository);
		OrderService orderService = new OrderService(orderRepository, userRepository, productRepository,
				variantRepository, inventoryService, auditService, communicationService, invoiceService,
				shippingAutomationService, paymentService, couponService, staffNotificationService, shippingService,
				securityValidator, affiliateCommissionService, affiliateCouponService, affiliateService);
		checkoutService = new CheckoutService(orderService, paymentService, userProfileService, validationService,
				savedCardRepository);

		productId = UUID.randomUUID();
		variantId = UUID.randomUUID();

		// orderRepository in-memory: createOrder grava, processPayment/updatePaymentInfo leem o MESMO objeto.
		lenient().when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
			Order o = inv.getArgument(0);
			orderStore.put(o.getId(), o);
			return o;
		});
		lenient().when(orderRepository.findById(anyString()))
				.thenAnswer(inv -> Optional.ofNullable(orderStore.get(inv.getArgument(0))));

		lenient().doNothing().when(securityValidator).validateField(anyString(), nullable(String.class), anyBoolean(),
				anyBoolean(), anyBoolean());
	}

	private void stubProductAndShipping(String variantPrice, BigDecimal shipping) {
		Product product = Product.builder().id(productId).title("Produto").active(true)
				.price(new BigDecimal(variantPrice)).build();
		ProductVariant variant = ProductVariant.builder().id(variantId).sku("SKU-1").title("Produto Var")
				.price(new BigDecimal(variantPrice)).stock(100).build();
		when(productRepository.findById(productId)).thenReturn(Optional.of(product));
		when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));
		when(shippingService.quote(anyString(), any(BigDecimal.class), nullable(String.class), anyList()))
				.thenReturn(new ShippingQuoteVO("Correios", true, false, shipping, null,
						List.of(new ShippingOptionVO("PAC", "Correios PAC", shipping, 3, false, null))));
	}

	private CheckoutProcessRequest cardRequest(int installments) {
		return CheckoutProcessRequest.create("João", "joao@test.com", "card", "visa", "tok_123", null, "12345678909",
				"CPF", "11999998888", installments,
				List.of(new CheckoutProcessRequest.CheckoutItem(productId, variantId, 1)),
				new CheckoutProcessRequest.CheckoutShipping("Rua A", "123", null, "Centro", "Cidade", "SP", "12345678",
						BigDecimal.ZERO, "PAC", "MELHOR_ENVIO", "Correios PAC"),
				null, BigDecimal.ZERO, false, null, null, null, null, null, "123");
	}

	private CheckoutProcessRequest pixRequest() {
		return pixRequest(null);
	}

	private CheckoutProcessRequest pixRequest(String couponCode) {
		return CheckoutProcessRequest.create("João", "joao@test.com", "pix", "pix", null, null, "12345678909", "CPF",
				"11999998888", 1, List.of(new CheckoutProcessRequest.CheckoutItem(productId, variantId, 1)),
				new CheckoutProcessRequest.CheckoutShipping("Rua A", "123", null, "Centro", "Cidade", "SP", "12345678",
						BigDecimal.ZERO, "PAC", "MELHOR_ENVIO", "Correios PAC"),
				couponCode, BigDecimal.ZERO, false, null, null, null, null, null, null);
	}

	@Test
	@DisplayName("Cartão 2x com juros: ordem gravada com base+parcelas e paidAmount com juros do MP")
	void cardInstallments_persistsBaseAndInterest() {
		stubProductAndShipping("100.00", BigDecimal.ZERO);
		when(gatewayPort.getOrCreateCustomerId(any())).thenReturn("cust-1");
		// MP autoriza parcelas 1x e 2x para o valor base.
		when(gatewayPort.getInstallments(any(BigDecimal.class), nullable(String.class), any(String.class)))
				.thenReturn(TransactionResult.builder()
						.rawPayload(Map.of("installments",
								List.of(Map.of("payer_costs",
										List.of(Map.of("installments", 1), Map.of("installments", 2))))))
						.build());
		// MP cobra com juros: base 100,00 → total_paid_amount 110,00 em 2x.
		when(gatewayPort.processPayment(any())).thenReturn(TransactionResult.builder().status("approved")
				.amount(new BigDecimal("100.00")).paidAmount(new BigDecimal("110.00")).sandbox(false)
				.rawPayload(Map.of("external_id", "ext-card-1")).build());

		UUID userId = UUID.randomUUID();
		UserPrincipal principal = UserPrincipal.create(userId.toString(), "João", "joao@test.com", null, List.of(),
				false);

		CheckoutResult result = checkoutService.processCheckout(cardRequest(2), principal);

		Order saved = orderStore.values().iterator().next();
		assertEquals(0, new BigDecimal("100.00").compareTo(saved.getTotalAmount()), "subtotal base (sem juros)");
		assertEquals(0, BigDecimal.ZERO.compareTo(saved.getDiscount()), "cartão não tem desconto PIX");
		assertEquals(2, saved.getInstallments(), "parcelas discriminadas na ordem");
		assertEquals(0, new BigDecimal("110.00").compareTo(saved.getPaidAmount()),
				"valor cobrado COM JUROS persistido na criação");
		assertEquals(0, new BigDecimal("110.00").compareTo(result.payment().paidAmount()),
				"paidAmount com juros propagado ao cliente");
		assertEquals("approved", result.payment().status());
	}

	@Test
	@DisplayName("PIX: ordem com desconto de 5% e paidAmount nulo na criação (pendente)")
	void pix_appliesDiscount_andLeavesPaidAmountNullUntilWebhook() {
		stubProductAndShipping("100.00", BigDecimal.ZERO);
		when(gatewayPort.getOrCreateCustomerId(any())).thenReturn("cust-1");
		// PIX pendente: sem total_paid_amount ainda (será confirmado via webhook).
		when(gatewayPort.processPayment(any())).thenReturn(TransactionResult.builder().status("pending")
				.amount(new BigDecimal("95.00")).sandbox(false)
				.rawPayload(Map.of("external_id", "ext-pix-1", "qr_code", "qr-xyz")).build());

		UUID userId = UUID.randomUUID();
		UserPrincipal principal = UserPrincipal.create(userId.toString(), "João", "joao@test.com", null, List.of(),
				false);

		CheckoutResult result = checkoutService.processCheckout(pixRequest(), principal);

		Order saved = orderStore.values().iterator().next();
		assertEquals(0, new BigDecimal("100.00").compareTo(saved.getTotalAmount()), "subtotal base");
		assertEquals(0, new BigDecimal("5.00").compareTo(saved.getDiscount()), "desconto PIX de 5%");
		assertEquals(0, new BigDecimal("95.00").compareTo(saved.getFinalTotal()), "finalTotal = 100 − 5");
		assertNull(saved.getPaidAmount(), "PIX pendente não grava paidAmount na criação (fica para o webhook)");
		assertEquals("pending", result.payment().status());
	}

	/**
	 * REGRESSÃO DO BUG (Fase 3): reproduz o incidente exato relatado — subtotal 129,
	 * frete 8,89, cupom 25% (32,25) e PIX 5%. Os descontos são SOMADOS (PIX 5% sobre o
	 * subtotal CHEIO = 6,45), então desconto = 38,70 e finalTotal = 99,19. O sistema
	 * havia cobrado 100,80 (PIX composto sobre 129−32,25 = 4,84). Este teste trava, de
	 * ponta a ponta e no número exato, tanto o valor gravado na ordem quanto o valor
	 * REALMENTE enviado ao gateway (Zero-Trust: PaymentRequest.amount == finalTotal).
	 */
	@Test
	@DisplayName("PIX + cupom 25% (bug 129→99,19): desconto somado e valor cobrado == finalTotal")
	void pixWithPercentageCoupon_chargesAdditiveFinalTotal_notCompound() {
		stubProductAndShipping("129.00", new BigDecimal("8.89"));
		when(gatewayPort.getOrCreateCustomerId(any())).thenReturn("cust-1");
		Coupon coupon = Coupon.builder().code("BEMVINDO25").build();
		// Validação de cupom da borda do checkout (CheckoutValidationService): subtotal real e cupom válido.
		when(validationService.calculateCartSubtotal(anyList())).thenReturn(new BigDecimal("129.00"));
		when(validationService.validateCoupon(eq("BEMVINDO25"), nullable(UUID.class), any(BigDecimal.class), anyList()))
				.thenReturn(CouponValidationResult.valid(coupon, new BigDecimal("32.25")));
		// CouponService (recálculo Zero-Trust dentro do OrderService) devolve 32,25 = 25% de 129.
		when(couponService.validate(eq("BEMVINDO25"), nullable(UUID.class), any(BigDecimal.class), anyList(),
				anyString())).thenReturn(CouponValidationResult.valid(coupon, new BigDecimal("32.25")));
		when(gatewayPort.processPayment(any())).thenReturn(TransactionResult.builder().status("pending")
				.amount(new BigDecimal("99.19")).sandbox(false)
				.rawPayload(Map.of("external_id", "ext-pix-coupon", "qr_code", "qr-xyz")).build());

		UUID userId = UUID.randomUUID();
		UserPrincipal principal = UserPrincipal.create(userId.toString(), "João", "joao@test.com", null, List.of(),
				false);

		CheckoutResult result = checkoutService.processCheckout(pixRequest("BEMVINDO25"), principal);

		Order saved = orderStore.values().iterator().next();
		assertEquals(0, new BigDecimal("129.00").compareTo(saved.getTotalAmount()), "subtotal base");
		assertEquals(0, new BigDecimal("8.89").compareTo(saved.getShippingCost()), "frete recalculado");
		assertEquals(0, new BigDecimal("38.70").compareTo(saved.getDiscount()),
				"desconto SOMADO = cupom 32,25 + PIX 6,45 (PIX sobre subtotal cheio, não composto)");
		assertEquals(0, new BigDecimal("99.19").compareTo(saved.getFinalTotal()),
				"finalTotal = 129 + 8,89 − 38,70 (não 100,80 do cálculo composto)");

		// Zero-Trust de valor: o que foi de fato cobrado no gateway é exatamente o finalTotal.
		ArgumentCaptor<PaymentRequest> captor = ArgumentCaptor.forClass(PaymentRequest.class);
		verify(gatewayPort).processPayment(captor.capture());
		assertEquals(0, new BigDecimal("99.19").compareTo(captor.getValue().getAmount()),
				"valor enviado ao gateway == finalTotal (99,19), nunca 100,80");
		assertEquals("pending", result.payment().status());
	}
}
