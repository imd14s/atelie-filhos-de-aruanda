package com.atelie.ecommerce.application.service.order;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.application.dto.shipping.ShippingQuoteRequest;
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
import com.atelie.ecommerce.domain.marketing.dto.EmailContext;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.domain.shipping.model.ShippingQuoteVO;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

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
	private com.atelie.ecommerce.application.service.order.ShippingAutomationService shippingAutomationService;

	@Mock
	private PaymentService paymentService;
	@Mock
	private CouponService couponService;
	@Mock
	private ShippingService shippingService;
	@Mock
	private StaffNotificationService staffNotificationService;
	@Mock
	private com.atelie.ecommerce.domain.common.validation.SecurityValidator securityValidator;

	@Mock
	private com.atelie.ecommerce.application.service.affiliate.AffiliateCommissionService affiliateCommissionService;

	@Mock
	private com.atelie.ecommerce.application.service.affiliate.AffiliateCouponService affiliateCouponService;

	@Mock
	private com.atelie.ecommerce.application.service.affiliate.AffiliateService affiliateService;

	private OrderService orderService;

	private UUID productId;
	private UUID variantId;
	private Product product;
	private ProductVariant variant;

	@BeforeEach
	void setUp() {
		orderService = new OrderService(orderRepository, userRepository, productRepository, variantRepository,
				inventoryService, auditService, communicationService, invoiceService, shippingAutomationService,
				paymentService, couponService, staffNotificationService, shippingService, securityValidator,
				affiliateCommissionService, affiliateCouponService, affiliateService);
		productId = UUID.randomUUID();
		variantId = UUID.randomUUID();

		lenient().doNothing().when(securityValidator).validateField(anyString(), anyString(), anyBoolean(),
				anyBoolean(), anyBoolean());

		product = Product.builder().id(productId).title("Produto Teste").active(true).price(new BigDecimal("100.00"))
				.build();

		variant = ProductVariant.builder().id(variantId).sku("SKU-123").price(new BigDecimal("90.00")).stock(10)
				.build();
	}

	@Test
	@DisplayName("Deve criar um pedido com sucesso sem cupom")
	void shouldCreateOrderSuccessfullyWithoutCoupon() {
		var itemReq = new com.atelie.ecommerce.domain.order.dto.CreateOrderRequest.OrderItem(productId, variantId, 2);
var domainRequest = com.atelie.ecommerce.domain.order.dto.CreateOrderRequest.create("STOREFRONT",
                UUID.randomUUID().toString(), "João", "joao@test.com", List.of(itemReq), "Rua A", "123", null, "Centro",
                "Cidade", "ST", "12345678", new BigDecimal("15.00"), "PAC", "Correios PAC", null, "pix", BigDecimal.ZERO, null,
                null, null, null, null, "12345678909", null, 1);

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));
        when(orderRepository.save(any(Order.class))).thenAnswer(i -> i.getArguments()[0]);

		// Mock ShippingService.quote
		when(shippingService.quote(anyString(), any(BigDecimal.class), nullable(String.class), anyList()))
				.thenReturn(new ShippingQuoteVO("Loggi", true, false, BigDecimal.TEN, null,
						List.of(new com.atelie.ecommerce.domain.shipping.model.ShippingOptionVO("PAC", "Loggi PAC",
								BigDecimal.TEN, 3, false, null))));

		Order result = orderService.createOrder(domainRequest, null);

		assertNotNull(result);
		assertEquals("João", result.getCustomerName());
		assertEquals(new BigDecimal("180.00"), result.getTotalAmount());
		verify(inventoryService).addMovement(any(), any(), anyInt(), anyString(), anyString());
	}

	@Test
	@DisplayName("Deve aprovar pedido")
	void shouldApproveOrderSuccessfully() {
		Order order = Order.builder().id(UUID.randomUUID().toString()).status(OrderStatus.PENDING).customerName("João")
				.customerEmail("joao@test.com").items(List.of()).totalAmount(BigDecimal.TEN).build();

		when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
		when(orderRepository.save(any(Order.class))).thenAnswer(i -> i.getArguments()[0]);

		orderService.approveOrder(UUID.fromString(order.getId()), null);

		assertEquals(OrderStatus.PAID, order.getStatus());
		verify(communicationService).sendAutomation(any(AutomationType.class), anyString(), any(EmailContext.class));
	}

	@ParameterizedTest
	@MethodSource("provideOrderCreationScenarios")
	@DisplayName("DDT: Deve validar a criação de pedidos")
	void createOrder_DDT(int quantity, BigDecimal shippingCost, BigDecimal expectedTotal, boolean shouldSucceed) {
		var itemReq = new com.atelie.ecommerce.domain.order.dto.CreateOrderRequest.OrderItem(productId, variantId,
				quantity);
var domainRequest = com.atelie.ecommerce.domain.order.dto.CreateOrderRequest.create("STOREFRONT",
                UUID.randomUUID().toString(), "João", "joao@test.com", List.of(itemReq), "Rua A", "123", null, "Centro",
                "Cidade", "ST", "12345678", shippingCost, "PAC", "Correios PAC", null, "pix", BigDecimal.ZERO, null, null, null,
                null, null, "12345678909", null, 1);

		if (shouldSucceed) {
            when(productRepository.findById(productId)).thenReturn(Optional.of(product));
            when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));
            when(orderRepository.save(any(Order.class))).thenAnswer(i -> i.getArguments()[0]);

			when(shippingService.quote(anyString(), any(BigDecimal.class), nullable(String.class), anyList()))
					.thenReturn(new ShippingQuoteVO("Correios", true, false, shippingCost, null,
							List.of(new com.atelie.ecommerce.domain.shipping.model.ShippingOptionVO("PAC",
									"Correios PAC", shippingCost, 3, false, null))));

			Order result = orderService.createOrder(domainRequest, null);

			assertNotNull(result);
			assertEquals(expectedTotal, result.getFinalTotal());
		} else {
			// Se quantity <= 0 o serviço deve lançar exceção (negócio)
			assertThrows(Exception.class, () -> orderService.createOrder(domainRequest, null));
		}
	}

	private static java.util.stream.Stream<Arguments> provideOrderCreationScenarios() {
		return java.util.stream.Stream.of(
				// Qtd 1, Preço 90.00 (variante), Frete 15.00, Desc PIX (4.50) -> Total 100.50
				Arguments.of(1, new BigDecimal("15.00"), new BigDecimal("100.50"), true),
				// Qtd 2, Preço 90.00, Frete 0.00, Desc PIX (9.00) -> Total 171.00
				Arguments.of(2, BigDecimal.ZERO, new BigDecimal("171.00"), true),
				// Qtd 0 -> Erro
				Arguments.of(0, BigDecimal.TEN, BigDecimal.ZERO, false));
	}

	@ParameterizedTest
	@MethodSource("provideStatusTransitionScenarios")
	@DisplayName("DDT: Deve validar transições de status do pedido")
	void statusTransitions_DDT(OrderStatus initialStatus, OrderStatus targetStatus, boolean isApproval) {
		Order order = Order.builder().id(UUID.randomUUID().toString()).status(initialStatus).customerName("João")
				.items(List.of()).totalAmount(BigDecimal.TEN).build();

		when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
		lenient().when(orderRepository.save(any(Order.class))).thenAnswer(i -> i.getArguments()[0]);

		if (isApproval) {
			orderService.approveOrder(UUID.fromString(order.getId()), null);
			assertEquals(targetStatus, order.getStatus());
		} else {
			// Adicionar outros fluxos se necessário
		}
	}

	private static java.util.stream.Stream<Arguments> provideStatusTransitionScenarios() {
		return java.util.stream.Stream.of(Arguments.of(OrderStatus.PENDING, OrderStatus.PAID, true));
	}

	// ==================================================================================
	// Money math — anti-regressão EXCLUSIVA do valor gravado na ordem.
	//
	// Cada cenário trava os valores EXATOS persistidos pela conta real de
	// OrderService.createOrder (preço da variante × qtd → subtotal; cupom; PIX 5%
	// sobre o subtotal cheio — descontos somados; teto; frete recalculado; finalTotal). Sem brechas: se
	// qualquer regra de dinheiro mudar, o cenário correspondente quebra.
	//
	// Regras (CouponDiscountPolicy / createOrder):
	//   subtotal       = Σ variant.price × qty
	//   couponDiscount = couponService.validate(...).discountAmount() (só se houver cupom)
	//   pixDiscount    = round2(0.05 × subtotal)   (só se paymentMethod=pix; somado ao cupom)
	//   discount       = couponDiscount + pixDiscount
	//   finalTotal     = subtotal + frete − discount
	//   cartão NÃO recebe desconto PIX; parcelas são gravadas em order.installments
	// ==================================================================================
	record MoneyScenario(String id, String paymentMethod, String variantPrice, int qty, String shipping,
			String couponDiscount, int installments, String expSubtotal, String expDiscount, String expShipping,
			String expFinalTotal) {
	}

	static java.util.stream.Stream<MoneyScenario> provideMoneyScenarios() {
		return java.util.stream.Stream.of(
				// PIX sem cupom: 100 → PIX 5% = 5.00 → final 100 + 20 − 5
				new MoneyScenario("M01-pix-sem-cupom", "pix", "100.00", 1, "20.00", null, 1, "100.00", "5.00", "20.00",
						"115.00"),
				// PIX + cupom fixo 10 (somados): PIX 5% × 100 = 5.00 → desc 10 + 5 = 15.00 → final 100 − 15.00
				new MoneyScenario("M02-pix-cupom", "pix", "100.00", 1, "0.00", "10.00", 1, "100.00", "15.00", "0.00",
						"85.00"),
				// Cartão sem cupom: cartão NÃO tem desconto PIX → desc 0 → final 100 + 20
				new MoneyScenario("M03-cartao-sem-desc", "card", "100.00", 1, "20.00", null, 3, "100.00", "0.00",
						"20.00", "120.00"),
				// Cartão + cupom 20 (sem PIX): desc 20 (teto não-PIX = 25) → final 100 − 20
				new MoneyScenario("M04-cartao-cupom", "card", "100.00", 1, "0.00", "20.00", 6, "100.00", "20.00", "0.00",
						"80.00"),
				// PIX multi-item: 50 × 3 = 150 → PIX 7.50 → final 150 + 10 − 7.50
				new MoneyScenario("M05-pix-multi", "pix", "50.00", 3, "10.00", null, 1, "150.00", "7.50", "10.00",
						"152.50"),
				// PIX + cupom com arredondamento HALF_UP: subtotal 99.90 × 0.05 = 4.995 → 5.00 → desc 10 + 5.00 = 15.00
				new MoneyScenario("M06-pix-cupom-arred", "pix", "99.90", 1, "0.00", "10.00", 1, "99.90", "15.00", "0.00",
						"84.90"),
				// REGRESSÃO DO BUG (Fase 3): subtotal 129, frete 8.89, cupom 25% (=32.25, valor que
				// CouponService.calculateDiscount produz) + PIX 5% sobre o subtotal CHEIO = 6.45 → SOMADOS
				// desc 38.70 → final 129 + 8.89 − 38.70 = 99.19. Se o PIX fosse COMPOSTO (sobre 129−32.25),
				// daria pix 4.84, desc 37.09, final 100.80 — o valor errado relatado. Trava a aditividade no
				// número exato do incidente; 38.70 = exatamente o teto PIX (30% de 129), também cobrindo a fronteira.
				new MoneyScenario("M07-pix-cupom25pct-bug129", "pix", "129.00", 1, "8.89", "32.25", 1, "129.00", "38.70",
						"8.89", "99.19"));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("provideMoneyScenarios")
	@DisplayName("Money math: ordem gravada com valor EXATO (subtotal, desconto, frete, total, parcelas)")
	void createOrder_moneyMath_isExact(MoneyScenario scenario) {
		ProductVariant scenarioVariant = ProductVariant.builder().id(variantId).sku("SKU-123")
				.price(new BigDecimal(scenario.variantPrice())).stock(100).build();

		var itemReq = new com.atelie.ecommerce.domain.order.dto.CreateOrderRequest.OrderItem(productId, variantId,
				scenario.qty());
		String couponCode = scenario.couponDiscount() != null ? "CUP" : null;
		var domainRequest = com.atelie.ecommerce.domain.order.dto.CreateOrderRequest.create("STOREFRONT",
				UUID.randomUUID().toString(), "João", "joao@test.com", List.of(itemReq), "Rua A", "123", null, "Centro",
				"Cidade", "ST", "12345678", new BigDecimal(scenario.shipping()), "PAC", "Correios PAC", null,
				scenario.paymentMethod(), BigDecimal.ZERO, couponCode, null, null, null, null, "12345678909", null,
				scenario.installments());

		when(productRepository.findById(productId)).thenReturn(Optional.of(product));
		when(variantRepository.findById(variantId)).thenReturn(Optional.of(scenarioVariant));
		when(orderRepository.save(any(Order.class))).thenAnswer(i -> i.getArguments()[0]);
		when(shippingService.quote(anyString(), any(BigDecimal.class), nullable(String.class), anyList()))
				.thenReturn(new ShippingQuoteVO("Correios", true, false, new BigDecimal(scenario.shipping()), null,
						List.of(new com.atelie.ecommerce.domain.shipping.model.ShippingOptionVO("PAC", "Correios PAC",
								new BigDecimal(scenario.shipping()), 3, false, null))));

		if (couponCode != null) {
			Coupon coupon = Coupon.builder().code(couponCode).build();
			when(couponService.validate(eq(couponCode), nullable(UUID.class), any(BigDecimal.class), anyList(),
					anyString())).thenReturn(CouponValidationResult.valid(coupon, new BigDecimal(scenario.couponDiscount())));
		}

		Order order = orderService.createOrder(domainRequest, null);

		assertEquals(0, new BigDecimal(scenario.expSubtotal()).compareTo(order.getTotalAmount()),
				scenario.id() + " subtotal (totalAmount)");
		assertEquals(0, new BigDecimal(scenario.expDiscount()).compareTo(order.getDiscount()),
				scenario.id() + " desconto");
		assertEquals(0, new BigDecimal(scenario.expShipping()).compareTo(order.getShippingCost()),
				scenario.id() + " frete");
		assertEquals(0, new BigDecimal(scenario.expFinalTotal()).compareTo(order.getFinalTotal()),
				scenario.id() + " finalTotal (subtotal + frete − desconto)");
		assertEquals(scenario.installments(), order.getInstallments(), scenario.id() + " parcelas discriminadas");
	}

	/**
	 * Defense-in-depth (sem brechas): se o desconto combinado (cupom + PIX) ultrapassar
	 * o teto de 30% do subtotal, a criação da ordem DEVE falhar — nunca gravar uma
	 * ordem com valor abaixo do permitido (evita a divergência tipo FRETE15).
	 */
	@Test
	@DisplayName("Money math: rejeita criação quando desconto combinado excede o teto (30% PIX)")
	void createOrder_rejectsDiscountAboveCap() {
		ProductVariant scenarioVariant = ProductVariant.builder().id(variantId).sku("SKU-123")
				.price(new BigDecimal("100.00")).stock(100).build();
		var itemReq = new com.atelie.ecommerce.domain.order.dto.CreateOrderRequest.OrderItem(productId, variantId, 1);
		var domainRequest = com.atelie.ecommerce.domain.order.dto.CreateOrderRequest.create("STOREFRONT",
				UUID.randomUUID().toString(), "João", "joao@test.com", List.of(itemReq), "Rua A", "123", null, "Centro",
				"Cidade", "ST", "12345678", BigDecimal.ZERO, "PAC", "Correios PAC", null, "pix", BigDecimal.ZERO, "CUP",
				null, null, null, null, "12345678909", null, 1);

		when(productRepository.findById(productId)).thenReturn(Optional.of(product));
		when(variantRepository.findById(variantId)).thenReturn(Optional.of(scenarioVariant));
		when(shippingService.quote(anyString(), any(BigDecimal.class), nullable(String.class), anyList()))
				.thenReturn(new ShippingQuoteVO("Correios", true, false, BigDecimal.ZERO, null,
						List.of(new com.atelie.ecommerce.domain.shipping.model.ShippingOptionVO("PAC", "Correios PAC",
								BigDecimal.ZERO, 3, false, null))));
		// Cupom devolve 30.00 (no teto). Com PIX somado: 30 + 0.05×100 = 5.00 = 35.00 > 30.00 (teto 30%).
		Coupon coupon = Coupon.builder().code("CUP").build();
		when(couponService.validate(eq("CUP"), nullable(UUID.class), any(BigDecimal.class), anyList(), anyString()))
				.thenReturn(CouponValidationResult.valid(coupon, new BigDecimal("30.00")));

		assertThrows(IllegalStateException.class, () -> orderService.createOrder(domainRequest, null));
		// E NUNCA persiste uma ordem nessa condição.
		verify(orderRepository, never()).save(any(Order.class));
	}

	/**
	 * Frete Zero-Trust: o valor de frete enviado pelo cliente é IGNORADO; a ordem grava
	 * o valor RECALCULADO pela cotação do servidor. Evita o cliente forjar um frete menor.
	 */
	@Test
	@DisplayName("Money math: frete gravado é o recalculado pelo servidor, não o enviado pelo cliente")
	void createOrder_usesRecalculatedShipping_notClientValue() {
		ProductVariant scenarioVariant = ProductVariant.builder().id(variantId).sku("SKU-123")
				.price(new BigDecimal("100.00")).stock(100).build();
		var itemReq = new com.atelie.ecommerce.domain.order.dto.CreateOrderRequest.OrderItem(productId, variantId, 1);
		// Cliente tenta forjar frete de 1,00 (e método cartão p/ não envolver desconto PIX).
		var domainRequest = com.atelie.ecommerce.domain.order.dto.CreateOrderRequest.create("STOREFRONT",
				UUID.randomUUID().toString(), "João", "joao@test.com", List.of(itemReq), "Rua A", "123", null, "Centro",
				"Cidade", "ST", "12345678", new BigDecimal("1.00"), "PAC", "Correios PAC", null, "card", BigDecimal.ZERO,
				null, null, null, null, null, "12345678909", null, 1);

		when(productRepository.findById(productId)).thenReturn(Optional.of(product));
		when(variantRepository.findById(variantId)).thenReturn(Optional.of(scenarioVariant));
		when(orderRepository.save(any(Order.class))).thenAnswer(i -> i.getArguments()[0]);
		// Cotação real do servidor devolve 25,00 — diferente do 1,00 forjado pelo cliente.
		when(shippingService.quote(anyString(), any(BigDecimal.class), nullable(String.class), anyList()))
				.thenReturn(new ShippingQuoteVO("Correios", true, false, new BigDecimal("25.00"), null,
						List.of(new com.atelie.ecommerce.domain.shipping.model.ShippingOptionVO("PAC", "Correios PAC",
								new BigDecimal("25.00"), 3, false, null))));

		Order order = orderService.createOrder(domainRequest, null);

		assertEquals(0, new BigDecimal("25.00").compareTo(order.getShippingCost()),
				"frete deve ser o recalculado (25,00), não o forjado pelo cliente (1,00)");
		assertEquals(0, new BigDecimal("125.00").compareTo(order.getFinalTotal()),
				"finalTotal = subtotal 100 + frete recalculado 25");
	}

	/**
	 * OrderItem (record) DEVE ser convertido para ShippingItem (POJO com
	 * getProductId/getQuantity) ao passar para o shippingService.quote(). Se passar
	 * o record diretamente, a reflection nos drivers (MelhorEnvioDriver,
	 * J3FlexDriver) falha ao chamar getMethod("getProductId") porque records usam
	 * productId() sem prefixo "get". Resultado: frete calculado com 0 produtos.
	 */
	@Test
	@DisplayName("Frete Zero-Trust: itens do pedido são convertidos de record para ShippingItem POJO")
	void createOrder_convertsOrderItemRecordToShippingItem() {
		var itemReq = new com.atelie.ecommerce.domain.order.dto.CreateOrderRequest.OrderItem(productId, variantId, 2);
		var domainRequest = com.atelie.ecommerce.domain.order.dto.CreateOrderRequest.create("STOREFRONT",
				UUID.randomUUID().toString(), "João", "joao@test.com", List.of(itemReq), "Rua A", "123", null, "Centro",
				"Cidade", "ST", "12345678", BigDecimal.TEN, "PAC", "Correios PAC", null, "pix", BigDecimal.ZERO, null,
				null, null, null, null, "12345678909", null, 1);

		when(productRepository.findById(productId)).thenReturn(Optional.of(product));
		when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));
		when(orderRepository.save(any(Order.class))).thenAnswer(i -> i.getArguments()[0]);

		@SuppressWarnings("rawtypes")
		ArgumentCaptor<List> itemsCaptor = ArgumentCaptor.forClass(List.class);
		when(shippingService.quote(anyString(), any(BigDecimal.class), nullable(String.class), itemsCaptor.capture()))
				.thenReturn(new ShippingQuoteVO("Correios", true, false, BigDecimal.TEN, null,
						List.of(new com.atelie.ecommerce.domain.shipping.model.ShippingOptionVO("PAC", "Correios PAC",
								BigDecimal.TEN, 3, false, null))));

		orderService.createOrder(domainRequest, null);

		List<?> capturedItems = itemsCaptor.getValue();
		assertNotNull(capturedItems, "itens não devem ser nulos");
		assertFalse(capturedItems.isEmpty(), "deve haver ao menos 1 item");

		Object firstItem = capturedItems.get(0);
		assertInstanceOf(ShippingQuoteRequest.ShippingItem.class, firstItem,
				"item deve ser ShippingItem (POJO com getProductId/getQuantity), não OrderItem record");

		var shippingItem = (ShippingQuoteRequest.ShippingItem) firstItem;
		assertEquals(productId, shippingItem.getProductId(),
				"productId deve ser preservado na conversão de OrderItem record para ShippingItem POJO");
		assertEquals(Integer.valueOf(2), shippingItem.getQuantity(),
				"quantity deve ser preservado na conversão de OrderItem record para ShippingItem POJO");
	}
}
