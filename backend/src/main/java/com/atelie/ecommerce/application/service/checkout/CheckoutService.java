package com.atelie.ecommerce.application.service.checkout;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.audit.ErrorLogService;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.application.service.user.UserProfileService;
import com.atelie.ecommerce.core.util.PiiMaskingUtil;
import com.atelie.ecommerce.domain.checkout.dto.CheckoutProcessRequest;
import com.atelie.ecommerce.domain.checkout.dto.CheckoutResult;
import com.atelie.ecommerce.domain.order.dto.CreateOrderRequest;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.payment.model.PaymentMetadata;
import com.atelie.ecommerce.domain.payment.model.PaymentRequest;
import com.atelie.ecommerce.domain.payment.model.PaymentResponse;
import com.atelie.ecommerce.infrastructure.persistence.payment.JpaSavedCardRepository;
import com.atelie.ecommerce.infrastructure.persistence.payment.entity.SavedCardEntity;

/**
 * Serviço de orquestração de checkout unificado. Responsável por garantir a
 * atomicidade do processo de compra, desde a criação do pedido até o
 * processamento efetivo do pagamento e atualização do perfil do usuário.
 */
@Service
public class CheckoutService {

	private static final Logger log = LoggerFactory.getLogger(CheckoutService.class);

	private final OrderService orderService;
	private final PaymentService paymentService;
	private final UserProfileService userProfileService;
	private final CheckoutValidationService validationService;
	private final JpaSavedCardRepository savedCardRepository;
	private final ErrorLogService errorLogService;

	public CheckoutService(OrderService orderService, PaymentService paymentService,
			UserProfileService userProfileService, CheckoutValidationService validationService,
			JpaSavedCardRepository savedCardRepository, ErrorLogService errorLogService) {
		this.orderService = orderService;
		this.paymentService = paymentService;
		this.userProfileService = userProfileService;
		this.validationService = validationService;
		this.savedCardRepository = savedCardRepository;
		this.errorLogService = errorLogService;
	}

	/**
	 * Processa um checkout completo para um usuário autenticado. Realiza a criação
	 * do pedido, processa o pagamento via gateway e registra movimentações.
	 *
	 * @param request
	 *            Dados do checkout (itens, endereço, método de pagamento) - Domain
	 *            Model
	 * @param principal
	 *            Dados do usuário autenticado no sistema
	 * @return CheckoutResult contendo o ID do pedido e o status do pagamento
	 */
	@Transactional
	public CheckoutResult processCheckout(CheckoutProcessRequest request, UserPrincipal principal) {
		log.info("Iniciando checkout para usuário: {}",
				(principal != null ? PiiMaskingUtil.maskEmail(principal.getEmail()) : "Anônimo"));
		try {

		// 1. Validar entradas para segurança (Zero Trust)
		validationService.validateSafeInput(request);

		UUID authenticatedUserId = principal != null ? UUID.fromString(principal.getId()) : null;

		// Validações de negócio (Fase 6)
		validationService.validateProductsExistAndActive(request.items());
		validationService.validateCartLimits(request.items());
		validationService.validateStock(request.items());

		// Validar cupom se informado
		if (request.couponCode() != null && !request.couponCode().isBlank()) {
			List<String> productIds = request.items().stream()
					.map(item -> item.productId() != null ? item.productId().toString() : null).filter(Objects::nonNull)
					.collect(Collectors.toList());

			// Calculate real cart subtotal from database prices (Zero Trust)
			// DO NOT use request.discount() as cartTotal — it is the client-side discount, not the cart total
			BigDecimal realCartSubtotal = validationService.calculateCartSubtotal(request.items());

			var couponValidation = authenticatedUserId != null
					? validationService.validateCoupon(request.couponCode(), authenticatedUserId, realCartSubtotal,
							productIds)
					: validationService.validateCoupon(request.couponCode(), null, request.customerEmail(),
							realCartSubtotal, productIds);

			if (!couponValidation.valid()) {
				throw new IllegalArgumentException(couponValidation.message());
			}
		}

		// 1. Preparar itens do pedido
		List<CreateOrderRequest.OrderItem> items = request.items().stream()
				.map(item -> new CreateOrderRequest.OrderItem(item.productId(), item.variantId(), item.quantity()))
				.collect(Collectors.toList());

		// 2. Extrair dados de frete
		BigDecimal shippingCost = request.shipping() != null && request.shipping().price() != null
				? request.shipping().price()
				: BigDecimal.ZERO;

		// 3. Extrair quoteId do frete (se existir)
		String quoteId = request.shipping() != null ? request.shipping().quoteId() : null;

		// 4. Criar o Pedido
		CreateOrderRequest orderRequest = new CreateOrderRequest("STOREFRONT", UUID.randomUUID().toString(),
				request.customerName(), request.customerEmail(), items,
				request.shipping() != null ? request.shipping().street() : null,
				request.shipping() != null ? request.shipping().number() : null,
				request.shipping() != null ? request.shipping().complement() : null,
				request.shipping() != null ? request.shipping().neighborhood() : null,
				request.shipping() != null ? request.shipping().city() : null,
				request.shipping() != null ? request.shipping().state() : null,
				request.shipping() != null ? request.shipping().zipCode() : null, shippingCost,
		request.shipping() != null ? request.shipping().serviceId() : null,
		request.shipping() != null ? request.shipping().serviceName() : null,
		request.shipping() != null ? request.shipping().providerCode() : null, request.paymentMethod(),
				request.discount(), request.couponCode(), authenticatedUserId, request.utmSource(), request.utmMedium(),
				request.utmCampaign(), request.customerDocument(), request.customerPhone(), request.installments(),
				quoteId);

		Order order = orderService.createOrder(orderRequest, principal);

		if (order == null || order.getId() == null) {
			throw new IllegalStateException("Falha ao criar pedido. Tente novamente.");
		}

		UUID orderId = UUID.fromString(order.getId());

		// 4. Atualizar perfil se necessário
		if (authenticatedUserId != null) {
			userProfileService.updateProfileIfMissing(authenticatedUserId, request.customerDocument(),
					request.customerDocumentType(), request.customerPhone());
		}

		// 5. Processar Pagamento
		BigDecimal finalTotal = order.getFinalTotal();

		String mpCustomerId = paymentService.getOrCreateCustomerId(authenticatedUserId);

        PaymentRequest paymentRequest = PaymentRequest.builder().orderId(orderId).amount(finalTotal)
            .customerName(request.customerName()).customerEmail(request.customerEmail())
            .customerDocument(request.customerDocument()).customerPhone(request.customerPhone())
            .customerId(mpCustomerId).paymentMethod(request.paymentMethod())
            .paymentMethodId(request.paymentMethodId()).token(request.paymentToken()).cardId(request.cardId())
            .installments(request.installments()).issuerId(request.issuerId()).deviceId(request.deviceId())
            .securityCode(request.securityCode())
            .attemptId(UUID.randomUUID().toString())
            .addressStreet(order.getShippingStreet()).addressNumber(order.getShippingNumber())
				.addressZipCode(order.getShippingZipCode()).addressState(order.getShippingState())
				.items(order.getItems() == null ? List.of() : order.getItems().stream()
						.map(item -> PaymentRequest.PaymentItem.builder().id(item.getProductId())
								.name(item.getProductTitle()).quantity(item.getQuantity())
								.unitPrice(item.getPrice()).build())
						.collect(Collectors.toList()))
				.build();

		PaymentResponse payment = paymentService.processPayment(paymentRequest);

		// 6. Vincular ID externo (Mercado Pago) ao Pedido e persistir o valor cobrado
		// (com juros) já na criação — não esperar o webhook. paidAmount vem null em
		// pagamentos assíncronos (PIX pendente) e é gravado depois pelo webhook.
		if (payment.metadata() != null && payment.metadata().externalId() != null) {
			orderService.updatePaymentInfo(orderId, payment.metadata().externalId(), payment.paidAmount());
		}

		// 7. Salvar Cartão (Background — não deve falhar o checkout)
		handleCardSaving(request, payment, mpCustomerId, authenticatedUserId);

		CheckoutResult.PaymentInfo paymentInfo = new CheckoutResult.PaymentInfo(payment.status(), "MERCADO_PAGO",
				payment.metadata() != null ? payment.metadata().externalId() : null,
				payment.metadata() != null ? payment.metadata().qrCode() : null,
				payment.metadata() != null ? payment.metadata().qrCodeBase64() : null, null, null, null,
				payment.paidAmount(),
				payment.metadata() != null ? payment.metadata().dateOfExpiration() : null);
		return new CheckoutResult(orderId, order.getStatus() != null ? order.getStatus().name() : "PENDING",
				paymentInfo);
		} catch (Exception exception) {
			java.util.Map<String, String> extra = new java.util.HashMap<>();
			extra.put("orderId", "N/A");
			extra.put("customerName", request.customerName() == null ? "N/A" : request.customerName());
			extra.put("customerEmail", request.customerEmail() == null ? "N/A" : request.customerEmail());
			extra.put("customerPhone", request.customerPhone() == null ? "N/A" : request.customerPhone());
			extra.put("paymentMethod", request.paymentMethod() == null ? "N/A" : request.paymentMethod());
			errorLogService.logSystemError(exception, null, principal, extra);
			throw exception;
		}
	}

	/**
	 * Confirma o salvamento do cartão e persiste o registro local em
	 * {@code saved_cards}. O registro no MP é efeito colateral do POST
	 * /v1/payments quando o driver envia {@code payer.type="customer"} junto
	 * com {@code payer.id}; este método espelha esse cartão em
	 * {@link SavedCardEntity} usando o {@code id} retornado em
	 * {@code payment.metadata.card.id} — sem o registro local, o
	 * CustomerCardController.listCards filtra o cartão e ele não aparece para
	 * o usuário em /perfil/cartoes (regressão histórica documentada em
	 * docs/MEMORIA.md).
	 *
	 * Idempotente: verifica {@code findByUserIdAndGatewayCardId} antes de
	 * inserir, então re-cobranças do mesmo cartão não duplicam linhas.
	 *
	 * @param request o pedido (lê {@code saveCard}, {@code paymentMethod} e
	 *                {@code paymentMethodId})
	 * @param payment a resposta MP (lê {@code metadata.card} para id e bandeira)
	 * @param mpCustomerId id do customer MP — sem ele, o salvamento é impossível
	 * @param authenticatedUserId UUID do usuário interno — chave do registro local
	 */
	private void handleCardSaving(CheckoutProcessRequest request, PaymentResponse payment, String mpCustomerId,
			UUID authenticatedUserId) {
		if (!Boolean.TRUE.equals(request.saveCard()) || !"card".equals(request.paymentMethod())) {
			return;
		}
		if (mpCustomerId == null) {
			log.warn("saveCard solicitado mas customer MP indisponível — cartão não pôde ser registrado.");
			return;
		}
		if (authenticatedUserId == null) {
			log.warn("saveCard solicitado mas usuário anônimo — sem como persistir saved_cards.");
			return;
		}
		PaymentMetadata.CardMetadata card = payment.metadata() != null ? payment.metadata().card() : null;
		String savedCardId = card != null ? card.id() : null;
		if (savedCardId == null || savedCardId.isBlank() || savedCardId.equals("null")) {
			log.info("saveCard solicitado para customer {} mas MP não retornou card.id — saved_cards não atualizada.",
					mpCustomerId);
			return;
		}

		try {
			if (savedCardRepository.findByUserIdAndGatewayCardId(authenticatedUserId, savedCardId).isPresent()) {
				log.debug("Cartão {} já existe em saved_cards para usuário {} — nada a fazer.", savedCardId,
						authenticatedUserId);
				return;
			}
			SavedCardEntity entity = SavedCardEntity.builder()
					.userId(authenticatedUserId)
					.gatewayCardId(savedCardId)
					.lastFourDigits(card.lastFourDigits())
					.paymentMethodId(request.paymentMethodId())
					.expirationMonth(card.expirationMonth())
					.expirationYear(card.expirationYear())
					.build();
			savedCardRepository.save(entity);
			log.info("Cartão {} persistido em saved_cards para usuário {} (customer MP {}).", savedCardId,
					authenticatedUserId, mpCustomerId);
		} catch (Exception persistError) {
			// Não pode quebrar o checkout — pagamento já foi aprovado.
			log.error("Falha ao persistir saved_cards para cartão {} (user {}): {}", savedCardId,
					authenticatedUserId, persistError.getMessage(), persistError);
		}
	}
}
