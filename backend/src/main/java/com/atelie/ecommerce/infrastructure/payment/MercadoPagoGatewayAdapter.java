package com.atelie.ecommerce.infrastructure.payment;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.application.dto.checkout.CheckoutShippingRequest;
import com.atelie.ecommerce.application.service.payment.MercadoPagoCustomerClient;
import com.atelie.ecommerce.domain.payment.model.PaymentRequest;
import com.atelie.ecommerce.domain.payment.model.SavedCard;
import com.atelie.ecommerce.domain.payment.model.TransactionResult;
import com.atelie.ecommerce.domain.payment.model.TransactionSearchResult;
import com.atelie.ecommerce.domain.payment.port.PaymentGatewayPort;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import com.atelie.ecommerce.infrastructure.serviceengine.ServiceOrchestrator;
import com.atelie.ecommerce.infrastructure.serviceengine.ServiceResult;

/**
 * Adaptador de infraestrutura para o Mercado Pago que implementa a interface de
 * domínio.
 */
@Component
@RequiredArgsConstructor
public class MercadoPagoGatewayAdapter implements PaymentGatewayPort {

    private final MercadoPagoCustomerClient client;
    private final ServiceOrchestrator orchestrator;
    private final MercadoPagoCategoryMapper categoryMapper;

	@Override
	public String getOrCreateCustomerId(UUID userId) {
		return client.getOrCreateCustomerId(userId);
	}

	@Override
	public SavedCard saveCard(String customerId, String cardToken) {
		return client.saveCard(customerId, cardToken);
	}

	@Override
	public List<SavedCard> listCards(String customerId) {
		return client.listCards(customerId);
	}

	@Override
	public String createCardToken(String customerId, String cardId, String securityCode) {
		return client.createCardToken(customerId, cardId, securityCode);
	}

	@Override
	public void deleteCard(String customerId, String cardId) {
		client.deleteCard(customerId, cardId);
	}

	@Override
	public TransactionResult processPayment(PaymentRequest request) {
		Map<String, Object> mpRequest = new HashMap<>();
		mpRequest.put("orderId", request.getOrderId().toString());
		mpRequest.put("amount", request.getAmount());
		mpRequest.put("customerName", request.getCustomerName());
		mpRequest.put("customerEmail", request.getCustomerEmail());
		mpRequest.put("customerDocument", request.getCustomerDocument());
		mpRequest.put("customerPhone", request.getCustomerPhone());
		mpRequest.put("customerDocumentType", request.getCustomerDocument() != null
				? (request.getCustomerDocument().replaceAll("\\D", "").length() > 11 ? "CNPJ" : "CPF")
				: null);
		mpRequest.put("device_id", request.getDeviceId());
		mpRequest.put("payer_id", request.getCustomerId());
		mpRequest.put("payment_method_id",
				request.getPaymentMethodId() != null ? request.getPaymentMethodId() : request.getPaymentMethod());
		mpRequest.put("payment_method", request.getPaymentMethod());

		// Antifraud: endereço para additional_info.shipments no driver.
		if (request.getAddressStreet() != null && !request.getAddressStreet().isBlank()) {
			CheckoutShippingRequest shipping = new CheckoutShippingRequest(
					request.getAddressStreet(),
					request.getAddressNumber(),
					null,
					request.getAddressDistrict(),
					request.getAddressCity(),
					request.getAddressState(),
					request.getAddressZipCode(),
		request.getAmount(),
		null,
		null,
		null,
		null);
			mpRequest.put("shipping", shipping);
		}

		if (request.getToken() != null) {
			mpRequest.put("token", request.getToken());
		}
		if (request.getCardId() != null) {
			mpRequest.put("cardId", request.getCardId());
		}
		if (request.getInstallments() != null) {
			mpRequest.put("installments", request.getInstallments());
		}
		if (request.getIssuerId() != null) {
			mpRequest.put("issuer_id", request.getIssuerId());
		}
        if (request.getSecurityCode() != null && !request.getSecurityCode().isBlank()) {
            mpRequest.put("securityCode", request.getSecurityCode());
        }
        if (request.getAttemptId() != null && !request.getAttemptId().isBlank()) {
            mpRequest.put("attemptId", request.getAttemptId());
        }

		// Compliance Mercado Pago - Itens
		if (request.getItems() != null && !request.getItems().isEmpty()) {
			List<Map<String, Object>> items = request.getItems().stream().map(item -> {
Map<String, Object> itemMap = new HashMap<>();
      itemMap.put("id", item.getId());
      itemMap.put("title", item.getName());
      itemMap.put("description", item.getDescription());
            itemMap.put("category_id", categoryMapper.map(item.getCategoryId(), item.getName()));
      itemMap.put("quantity", item.getQuantity());
      itemMap.put("unit_price", item.getUnitPrice().doubleValue());
      return itemMap;
			}).collect(Collectors.toList());
			mpRequest.put("items", items);
		}

		ServiceResult result = orchestrator.execute(ServiceType.PAYMENT, mpRequest, "PRODUCTION");
		return mapToTransactionResult(result);
	}

	@Override
	public TransactionResult refund(String externalId, BigDecimal amount) {
		Map<String, Object> request = new HashMap<>();
		request.put("action", "REFUND");
		request.put("paymentId", externalId);
		if (amount != null)
			request.put("amount", amount);

		ServiceResult result = orchestrator.execute(ServiceType.PAYMENT, request, "PRODUCTION");
		return mapToTransactionResult(result);
	}

	@Override
	public TransactionResult searchByReference(String externalReference) {
		Map<String, Object> request = new HashMap<>();
		request.put("action", "SEARCH");
		request.put("external_reference", externalReference);

		ServiceResult result = orchestrator.execute(ServiceType.PAYMENT, request, "PRODUCTION");
		return mapToTransactionResult(result);
	}

	@Override
	public TransactionResult getInstallments(BigDecimal amount, String cardBin, String paymentMethodId) {
		Map<String, Object> request = new HashMap<>();
		request.put("action", "GET_INSTALLMENTS");
		request.put("amount", amount);
		if (cardBin != null)
			request.put("bin", cardBin);
		if (paymentMethodId != null)
			request.put("payment_method_id", paymentMethodId);

		ServiceResult result = orchestrator.execute(ServiceType.PAYMENT, request, "PRODUCTION");
		return mapToTransactionResult(result);
	}

	@Override
	@SuppressWarnings("unchecked")
	public TransactionSearchResult searchTransactions(int page, int size) {
		Map<String, Object> request = new HashMap<>();
		request.put("action", "SEARCH");
		request.put("offset", page * size);
		request.put("limit", size);

		ServiceResult result = orchestrator.execute(ServiceType.PAYMENT, request, "PRODUCTION");

		if (result == null || !result.success()) {
			return TransactionSearchResult.builder().transactions(List.of()).total(0).offset(page * size).limit(size)
					.build();
		}

		Map<String, Object> payload = result.payload();
		List<Map<String, Object>> results = (List<Map<String, Object>>) payload.getOrDefault("results", List.of());
		Map<String, Object> paging = (Map<String, Object>) payload.getOrDefault("paging", Map.of());

		List<com.atelie.ecommerce.domain.payment.model.TransactionSummary> summaries = results.stream()
				.map(this::mapToTransactionSummary).collect(Collectors.toList());

		return TransactionSearchResult.builder().transactions(summaries)
				.total(paging.get("total") != null ? Long.parseLong(paging.get("total").toString()) : results.size())
				.offset(page * size).limit(size).build();
	}

	private com.atelie.ecommerce.domain.payment.model.TransactionSummary mapToTransactionSummary(
			Map<String, Object> summaryMap) {
		if (summaryMap == null)
			return null;

		return new com.atelie.ecommerce.domain.payment.model.TransactionSummary(
				summaryMap.get("id") != null ? summaryMap.get("id").toString() : null,
				summaryMap.get("external_reference") != null ? summaryMap.get("external_reference").toString() : null,
				(String) summaryMap.getOrDefault("status", "pending"), (String) summaryMap.get("status_detail"),
				(String) summaryMap.get("payment_method_id"),
				summaryMap.get("transaction_amount") != null ? new BigDecimal(summaryMap.get("transaction_amount").toString()) : null,
				summaryMap.get("date_created") != null
						? java.time.OffsetDateTime.parse(summaryMap.get("date_created").toString())
						: null,
				summaryMap.get("date_last_updated") != null
						? java.time.OffsetDateTime.parse(summaryMap.get("date_last_updated").toString())
						: null);
	}

	@Override
	public TransactionResult findByExternalId(String paymentId, boolean isLiveMode) {
		Map<String, Object> request = new HashMap<>();
		request.put("action", "GET");
		request.put("paymentId", paymentId);

		String environment = isLiveMode ? "PRODUCTION" : "SANDBOX";
		ServiceResult result = orchestrator.execute(ServiceType.PAYMENT, request, environment);

		TransactionResult transactionResult = mapToTransactionResult(result);
		if (isLiveMode && transactionResult != null) {
			return TransactionResult.builder().externalId(transactionResult.getExternalId())
				.externalReference(transactionResult.getExternalReference()).status(transactionResult.getStatus())
				.statusDetail(transactionResult.getStatusDetail()).paymentMethodId(transactionResult.getPaymentMethodId()).amount(transactionResult.getAmount())
				.paidAmount(transactionResult.getPaidAmount()).installments(transactionResult.getInstallments())
				.qrCode(transactionResult.getQrCode()).qrCodeBase64(transactionResult.getQrCodeBase64()).ticketUrl(transactionResult.getTicketUrl())
				.error(transactionResult.isError()).errorMessage(transactionResult.getErrorMessage()).sandbox(false)
				.rawPayload(transactionResult.getRawPayload()).build();
		}
    return transactionResult;
	}

	private TransactionResult mapToTransactionResult(ServiceResult result) {
		if (result == null)
			return TransactionResult.builder().error(true).errorMessage("Resultado vazio do gateway.").build();

		Map<String, Object> payload = result.payload();

		BigDecimal paidAmount = null;
		if (payload.get("total_paid_amount") != null) {
			paidAmount = new BigDecimal(payload.get("total_paid_amount").toString());
		} else if (payload.get("transaction_details") instanceof Map<?, ?> txDetails
				&& txDetails.get("total_paid_amount") != null) {
			paidAmount = new BigDecimal(txDetails.get("total_paid_amount").toString());
		}

		Integer installments = null;
		if (payload.get("installments") instanceof Number instNum) {
			installments = instNum.intValue();
		}
		return TransactionResult.builder().externalId(payload.get("id") != null ? payload.get("id").toString() : null)
				.externalReference(
						payload.get("external_reference") != null ? payload.get("external_reference").toString() : null)
				.status((String) payload.getOrDefault("status", "pending"))
				.statusDetail((String) payload.get("status_detail"))
				.paymentMethodId((String) payload.get("payment_method_id"))
				.amount(payload.get("transaction_amount") != null
						? new BigDecimal(payload.get("transaction_amount").toString())
						: null)
				.paidAmount(paidAmount)
				.installments(installments)
				.qrCode((String) payload.get("qr_code")).qrCodeBase64((String) payload.get("qr_code_base64"))
				.ticketUrl((String) payload.get("ticket_url")).error(!result.success())
				.errorMessage((String) payload.get("message")).rawPayload(payload).build();
	}

	// ========== Assinaturas Recorrentes ==========

	@Override
	public String createSubscription(Map<String, Object> subscriptionData) {
		Map<String, Object> request = new HashMap<>();
		request.put("action", "CREATE_SUBSCRIPTION");
		request.putAll(subscriptionData);

		ServiceResult result = orchestrator.execute(ServiceType.PAYMENT, request, "PRODUCTION");

		if (result == null || !result.success()) {
			throw new RuntimeException("Falha ao criar assinatura no Mercado Pago: "
					+ (result != null ? result.payload().get("message") : "Resultado nulo"));
		}

		Map<String, Object> payload = result.payload();
		return (String) payload.get("id");
	}

	@Override
	public void cancelSubscription(String subscriptionId) {
		Map<String, Object> request = new HashMap<>();
		request.put("action", "CANCEL_SUBSCRIPTION");
		request.put("subscriptionId", subscriptionId);

		orchestrator.execute(ServiceType.PAYMENT, request, "PRODUCTION");
	}

	@Override
	public Map<String, Object> getSubscription(String subscriptionId) {
		Map<String, Object> request = new HashMap<>();
		request.put("action", "GET_SUBSCRIPTION");
		request.put("subscriptionId", subscriptionId);

		ServiceResult result = orchestrator.execute(ServiceType.PAYMENT, request, "PRODUCTION");

		if (result == null || !result.success()) {
			return Map.of();
		}
		return result.payload();
	}

	@Override
	public TransactionResult chargeSubscription(String subscriptionId, BigDecimal amount) {
		Map<String, Object> request = new HashMap<>();
		request.put("action", "CHARGE_SUBSCRIPTION");
		request.put("subscriptionId", subscriptionId);
		request.put("amount", amount);

		ServiceResult result = orchestrator.execute(ServiceType.PAYMENT, request, "PRODUCTION");
		return mapToTransactionResult(result);
	}
}
