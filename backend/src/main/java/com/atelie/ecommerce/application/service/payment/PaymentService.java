package com.atelie.ecommerce.application.service.payment;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.atelie.ecommerce.application.service.payment.dto.CreatePixPaymentRequest;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.ForbiddenException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.exception.PaymentProcessingException;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.domain.payment.model.PaymentMetadata;
import com.atelie.ecommerce.domain.payment.model.PaymentRequest;
import com.atelie.ecommerce.domain.payment.model.PaymentResponse;
import com.atelie.ecommerce.domain.payment.model.SavedCard;
import com.atelie.ecommerce.domain.payment.model.TransactionResult;
import com.atelie.ecommerce.domain.payment.model.TransactionSearchResult;
import com.atelie.ecommerce.domain.payment.port.PaymentGatewayPort;

/**
 * Serviço de aplicação para gestão de pagamentos. Implementa a lógica de
 * negócio e segurança Zero Trust. Alinhado com a Mega Operação de
 * Profissionalização na Fase 12-B.
 */
@Service
@RequiredArgsConstructor
public class PaymentService {

	private final PaymentGatewayPort gatewayPort;
	private final OrderRepository orderRepository;

	@Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.StaffNotificationService staffNotificationService;
	@Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.AlertDeduplicationService alertDeduplicationService;

	public String getOrCreateCustomerId(UUID userId) {
		return gatewayPort.getOrCreateCustomerId(userId);
	}

	public SavedCard saveCard(String customerId, String cardToken) {
		return gatewayPort.saveCard(customerId, cardToken);
	}

	public List<SavedCard> listCards(String customerId) {
		return gatewayPort.listCards(customerId);
	}

	public void deleteCard(String customerId, String cardId) {
		gatewayPort.deleteCard(customerId, cardId);
	}

	/** Processa um pagamento genérico com validação Zero Trust. */
	public PaymentResponse processPayment(PaymentRequest request) {
		UUID orderId = request.getOrderId();
		BigDecimal amount = request.getAmount();

		Order order = orderRepository.findById(orderId.toString())
				.orElseThrow(() -> new NotFoundException("Pedido não encontrado: " + orderId));

		// Segurança Zero Trust: Validação de integridade do montante
		if (amount.compareTo(BigDecimal.ZERO) <= 0) {
			throw new BusinessException("invalid amount: O valor do pagamento deve ser maior que zero.");
		}

		// Segurança Zero Trust: Validação de montante
		BigDecimal expectedAmount = order.getTotalAmount()
				.add(order.getShippingCost() != null ? order.getShippingCost() : BigDecimal.ZERO)
				.subtract(order.getDiscount() != null ? order.getDiscount() : BigDecimal.ZERO);

		BigDecimal normalizedAmount = amount.setScale(2, RoundingMode.HALF_UP);
		BigDecimal normalizedExpected = expectedAmount.setScale(2, RoundingMode.HALF_UP);
		if (normalizedExpected.compareTo(normalizedAmount) != 0) {
			sendPaymentInconsistencyAlert(orderId, normalizedExpected, normalizedAmount);
			throw new ForbiddenException("Divergência de valores no pagamento.");
		}

		// Validação de parcelas para pagamento com cartão
		validateInstallments(request);

		// Se tiver cardId e customerId, mas não token, tenta gerar token (One-Click)
		String customerId = request.getCustomerId();
		String cardId = request.getCardId();
		String token = request.getToken();

		if (cardId != null && customerId != null && token == null) {
			try {
				token = gatewayPort.createCardToken(customerId, cardId, request.getSecurityCode());
        } catch (RuntimeException exception) {
            throw new PaymentProcessingException("Falha ao tokenizar cartão: " + exception.getMessage());
			}
			request = request.toBuilder().token(token).build();
		}

		// Validação: cartão deve ter token ou cardId
		String paymentMethod = request.getPaymentMethod();
		if (paymentMethod != null && paymentMethod.toLowerCase().contains("card")) {
			if (request.getToken() == null && request.getCardId() == null) {
				throw new PaymentProcessingException(
						"Falha no pagamento: token ou cardId é obrigatório para pagamento com cartão.");
			}
		}

		TransactionResult result = gatewayPort.processPayment(request);

		if (result.isError()) {
			throw new PaymentProcessingException("Falha no pagamento: " + result.getErrorMessage());
		}

		Map<String, Object> rawPayload = result.getRawPayload();

	PaymentMetadata.CardMetadata cardMetadata = null;
		if (rawPayload != null && rawPayload.get("card") instanceof Map<?, ?> cardData) {
			Object rawCardId = cardData.get("id");
			Object rawLastFour = cardData.get("last_four_digits");
			Object rawCardholder = cardData.get("cardholder_name");
			cardMetadata = new PaymentMetadata.CardMetadata(
				rawCardId != null ? rawCardId.toString() : null,
				rawLastFour != null ? rawLastFour.toString() : null,
				cardData.get("expiration_month") instanceof Number month ? month.intValue() : null,
				cardData.get("expiration_year") instanceof Number year ? year.intValue() : null,
				rawCardholder != null ? rawCardholder.toString() : null);
		}

		PaymentMetadata metadata = null;
		if (rawPayload != null) {
			metadata = new PaymentMetadata((String) rawPayload.get("qr_code"),
					(String) rawPayload.get("qr_code_base64"), (String) rawPayload.get("status_detail"),
					(String) rawPayload.get("external_id"), (String) rawPayload.get("mp_public_key_used"),
					(String) rawPayload.get("date_of_expiration"),
					cardMetadata);
		}

		return new PaymentResponse(result.getStatus(), "MERCADO_PAGO", result.getAmount(), result.getPaidAmount(),
				result.isSandbox(), metadata);
	}

	/**
	 * Valida o número de parcelas consultando o Mercado Pago.
	 *
	 * <p>Pré-validações locais (mantidas):
	 * <ul>
	 *   <li>Pagamento sem "card" no método → ignora (PIX/boleto não têm parcelas).</li>
	 *   <li>Parcelas {@code <= 0} → {@link BusinessException} (não chama MP).</li>
	 *   <li>Parcelas == 1 → aceita sem consulta (1x à vista sempre é válido).</li>
	 * </ul>
	 *
	 * <p>Para parcelas > 1, consulta {@code GET /v1/payment_methods/installments} no MP
	 * e checa se o número solicitado existe em {@code payer_costs[].installments}. Lista
	 * vazia ou falha de comunicação → {@link BusinessException} com mensagem amigável
	 * (sem expor access token ou URL interna).
	 */
	private void validateInstallments(PaymentRequest request) {
		String paymentMethod = request.getPaymentMethod();
		if (paymentMethod == null || !paymentMethod.toLowerCase().contains("card")) {
			return;
		}

		Integer installments = request.getInstallments();
		if (installments == null) {
			installments = 1;
		}

		if (installments <= 0) {
			throw new BusinessException("Número de parcelas deve ser maior que zero.");
		}

		if (installments == 1) {
			return;
		}

		List<Integer> allowedInstallments = fetchAllowedInstallments(request.getAmount(),
				request.getPaymentMethodId());
		if (!allowedInstallments.contains(installments)) {
			throw new BusinessException("Parcelamento não disponível: " + installments
					+ " parcelas não permitidas para este pagamento. Permitidos: " + allowedInstallments);
		}
	}

	/**
	 * Consulta a lista de parcelas permitidas pelo Mercado Pago para um dado
	 * valor + payment_method_id.
	 *
	 * <p>Não recebe o BIN do cartão por design — o backend nem sempre tem essa
	 * informação no momento da validação. Sem BIN o MP retorna o leque genérico
	 * por bandeira, o que é suficiente para barrar requisições obviamente
	 * inválidas (ex.: 18x em Visa quando o padrão é até 12x). A rejeição final
	 * por emissor continua sendo do MP no {@code executePayment}.
	 *
	 * @return lista de números de parcelas válidas (ex.: {@code [1, 2, 3, ... 12]}).
	 * @throws BusinessException se o MP retorna lista vazia ou falha de comunicação.
	 */
	@SuppressWarnings("unchecked")
	private List<Integer> fetchAllowedInstallments(BigDecimal amount, String paymentMethodId) {
		TransactionResult result;
		try {
			result = gatewayPort.getInstallments(amount, null, paymentMethodId);
		} catch (RuntimeException exception) {
			throw new BusinessException("Não foi possível validar parcelas no momento. Tente novamente.");
		}

		if (result == null || result.isError() || result.getRawPayload() == null) {
			throw new BusinessException("Não foi possível validar parcelas no momento. Tente novamente.");
		}

		Object rawInstallments = result.getRawPayload().get("installments");
		if (!(rawInstallments instanceof List<?> methodsList) || methodsList.isEmpty()) {
			throw new BusinessException("Parcelamento não disponível para esta combinação de cartão e valor.");
		}

		List<Integer> allowed = new ArrayList<>();
		for (Object methodEntry : methodsList) {
			if (!(methodEntry instanceof Map<?, ?> methodMap)) {
				continue;
			}
			Object payerCosts = methodMap.get("payer_costs");
			if (!(payerCosts instanceof List<?> costsList)) {
				continue;
			}
			for (Object costEntry : costsList) {
				if (!(costEntry instanceof Map<?, ?> costMap)) {
					continue;
				}
				Object installmentsObj = costMap.get("installments");
				if (installmentsObj instanceof Number numberValue) {
					allowed.add(numberValue.intValue());
				}
			}
		}

		if (allowed.isEmpty()) {
			throw new BusinessException("Parcelamento não disponível para esta combinação de cartão e valor.");
		}
		return allowed;
	}

	/** Atalho para criação de pagamento PIX. */
	public PaymentResponse createPixPayment(UUID orderId, String customerName, String customerEmail, BigDecimal amount,
			String customerDocument, String deviceId) {
		PaymentRequest request = PaymentRequest.builder().orderId(orderId).amount(amount).customerName(customerName)
				.customerEmail(customerEmail).customerDocument(customerDocument).paymentMethod("pix")
				.paymentMethodId("pix").deviceId(deviceId).build();
		return processPayment(request);
	}

	/** Atalho para criação de pagamento PIX via DTO. */
	public PaymentResponse createPixPayment(UUID orderId, CreatePixPaymentRequest request, String deviceId) {
		return createPixPayment(orderId, null, request.email(), request.amount(), request.cpf(), deviceId);
	}

	/** Realiza o estorno de um pagamento. */
	public TransactionResult refundPayment(String externalId, BigDecimal amount) {
		try {
			TransactionResult result = gatewayPort.refund(externalId, amount);
			if (result != null && result.isError()) {
				sendRefundFailedAlert(externalId, result.getErrorMessage());
			}
			return result;
		} catch (Exception exception) {
			sendRefundFailedAlert(externalId, exception.getMessage());
			throw exception;
		}
	}

	/** Busca um pagamento pela referência. */
	public TransactionResult searchPaymentByReference(String externalReference) {
		return gatewayPort.searchByReference(externalReference);
	}

	/** Obtém as opções de parcelamento. */
	public TransactionResult getInstallments(BigDecimal amount, String cardBin, String paymentMethodId) {
		if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
			throw new BusinessException("Valor deve ser maior que zero para consultar parcelas.");
		}
		return gatewayPort.getInstallments(amount, cardBin, paymentMethodId);
	}

	/**
	 * Busca transações de forma paginada para gestão administrativa. Alinhado com a
	 * Onda 5 da Mega Operação de Profissionalização.
	 */
	public TransactionSearchResult listTransactions(int page, int size) {
		return gatewayPort.searchTransactions(page, size);
	}

	/** Busca um pagamento específico pelo seu ID no provedor externo. */
	public TransactionResult findByExternalId(String paymentId, boolean isLiveMode) {
		return gatewayPort.findByExternalId(paymentId, isLiveMode);
	}

	private void sendPaymentInconsistencyAlert(UUID orderId, BigDecimal expected, BigDecimal received) {
		if (staffNotificationService == null || alertDeduplicationService == null) {
			return;
		}
		String alertKey = "PAYMENT_INCONSISTENCY:" + (orderId == null ? "NA" : orderId.toString());
		if (!alertDeduplicationService.shouldSend(alertKey, com.atelie.ecommerce.application.service.notification.AlertDeduplicationService.P1_WINDOW,
				System.currentTimeMillis())) {
			return;
		}
		try {
			java.util.Map<String, Object> context = new java.util.HashMap<>();
			context.put("order_id", orderId == null ? "" : orderId.toString());
			context.put("expected_amount", expected == null ? "" : expected.toPlainString());
			context.put("received_amount", received == null ? "" : received.toPlainString());
			staffNotificationService.notifyStaff(
					com.atelie.ecommerce.domain.notification.model.StaffNotificationType.PAYMENT_INCONSISTENCY, context);
		} catch (Exception ignored) {
			// nunca mascarar a resposta original
		}
	}

	private void sendRefundFailedAlert(String externalId, String reason) {
		if (staffNotificationService == null || alertDeduplicationService == null) {
			return;
		}
		String alertKey = "REFUND_FAILED:" + (externalId == null ? "NA" : externalId);
		if (!alertDeduplicationService.shouldSend(alertKey, com.atelie.ecommerce.application.service.notification.AlertDeduplicationService.P2_WINDOW,
				System.currentTimeMillis())) {
			return;
		}
		try {
			java.util.Map<String, Object> context = new java.util.HashMap<>();
			context.put("external_id", externalId == null ? "" : externalId);
			context.put("reason", reason == null ? "" : reason);
			// Reusa tipo de inconsistência de pagamento como alerta de refund falho? 
			// Não existe tipo específico de refund; usar PAYMENT_INCONSISTENCY.
			staffNotificationService.notifyStaff(
					com.atelie.ecommerce.domain.notification.model.StaffNotificationType.PAYMENT_INCONSISTENCY, context);
		} catch (Exception ignored) {
		}
	}
}
