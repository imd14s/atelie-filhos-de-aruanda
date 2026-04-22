package com.atelie.ecommerce.application.service.payment;


import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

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
import lombok.RequiredArgsConstructor;
/**
 * Serviço de aplicação para gestão de pagamentos.
 * Implementa a lógica de negócio e segurança Zero Trust.
 * Alinhado com a Mega Operação de Profissionalização na Fase 12-B.
 */
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentGatewayPort gatewayPort;
    private final OrderRepository orderRepository;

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

    /**
     * Processa um pagamento genérico com validação Zero Trust.
     */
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
	
	if (expectedAmount.compareTo(amount) != 0) {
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
                token = gatewayPort.createCardToken(customerId, cardId, null);
            } catch (RuntimeException e) {
                throw new PaymentProcessingException("Falha ao tokenizar cartão: " + e.getMessage());
            }
            request = request.toBuilder().token(token).build();
        }

        // Validação: cartão deve ter token ou cardId
        String paymentMethod = request.getPaymentMethod();
        if (paymentMethod != null && paymentMethod.toLowerCase().contains("card")) {
            if (request.getToken() == null && request.getCardId() == null) {
                throw new PaymentProcessingException("Falha no pagamento: token ou cardId é obrigatório para pagamento com cartão.");
            }
        }

        TransactionResult result = gatewayPort.processPayment(request);

        if (result.isError()) {
            throw new PaymentProcessingException("Falha no pagamento: " + result.getErrorMessage());
        }

        Map<String, Object> rawPayload = result.getRawPayload();
        
        PaymentMetadata.CardMetadata cardMetadata = null;
        if (rawPayload != null && rawPayload.get("card") instanceof Map<?, ?> cardData) {
            cardMetadata = new PaymentMetadata.CardMetadata(
                (String) cardData.get("id"),
                (String) cardData.get("last_four_digits"),
                cardData.get("expiration_month") instanceof Integer month ? month : null,
                cardData.get("expiration_year") instanceof Integer year ? year : null,
                (String) cardData.get("cardholder_name")
            );
        }

        PaymentMetadata metadata = null;
        if (rawPayload != null) {
            metadata = new PaymentMetadata(
                (String) rawPayload.get("qr_code"),
                (String) rawPayload.get("qr_code_base64"),
                (String) rawPayload.get("status_detail"),
                (String) rawPayload.get("external_id"),
                (String) rawPayload.get("mp_public_key_used"),
                cardMetadata
            );
        }

        return new PaymentResponse(
                result.getStatus(),
                "MERCADO_PAGO",
                result.getAmount(),
                result.isSandbox(),
                metadata
        );
    }

    /**
     * Valida as parcelas do pagamento com cartão.
     * Regras: 1-12 parcelas, valor mínimo por parcela.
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

        if (installments > 12) {
            throw new BusinessException("Número máximo de parcelas é 12. Solicitado: " + installments);
        }

        // Validação de parcela mínima (R$ 20,00 padrão)
        BigDecimal minInstallmentAmount = new BigDecimal("20.00");
        BigDecimal installmentValue = request.getAmount().divide(BigDecimal.valueOf(installments), 2, java.math.RoundingMode.HALF_UP);
        if (installmentValue.compareTo(minInstallmentAmount) < 0) {
            throw new BusinessException("Valor da parcela mínima não atingido. Mínimo: R$ " + minInstallmentAmount +
                    ", Valor calculado: R$ " + installmentValue);
        }
    }

    /**
     * Atalho para criação de pagamento PIX.
     */
    public PaymentResponse createPixPayment(UUID orderId, String customerName, String customerEmail,
            BigDecimal amount, String customerDocument, String deviceId) {
        PaymentRequest request = PaymentRequest.builder()
                .orderId(orderId)
                .amount(amount)
                .customerName(customerName)
                .customerEmail(customerEmail)
                .customerDocument(customerDocument)
                .paymentMethod("pix")
                .paymentMethodId("pix")
                .deviceId(deviceId)
                .build();
        return processPayment(request);
    }

    /**
     * Atalho para criação de pagamento PIX via DTO.
     */
    public PaymentResponse createPixPayment(UUID orderId, CreatePixPaymentRequest request, String deviceId) {
        return createPixPayment(orderId, null, request.email(), request.amount(), request.cpf(), deviceId);
    }

    /**
     * Realiza o estorno de um pagamento.
     */
    public TransactionResult refundPayment(String externalId, BigDecimal amount) {
        return gatewayPort.refund(externalId, amount);
    }

    /**
     * Busca um pagamento pela referência.
     */
    public TransactionResult searchPaymentByReference(String externalReference) {
        return gatewayPort.searchByReference(externalReference);
    }

    /**
     * Obtém as opções de parcelamento.
     */
    public TransactionResult getInstallments(BigDecimal amount, String cardBin, String paymentMethodId) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Valor deve ser maior que zero para consultar parcelas.");
        }
        return gatewayPort.getInstallments(amount, cardBin, paymentMethodId);
    }

    /**
     * Busca transações de forma paginada para gestão administrativa.
     * Alinhado com a Onda 5 da Mega Operação de Profissionalização.
     */
    public TransactionSearchResult listTransactions(int page, int size) {
        return gatewayPort.searchTransactions(page, size);
    }

    /**
     * Busca um pagamento específico pelo seu ID no provedor externo.
     */
    public TransactionResult findByExternalId(String paymentId, boolean isLiveMode) {
        return gatewayPort.findByExternalId(paymentId, isLiveMode);
    }
}
