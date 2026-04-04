package com.atelie.ecommerce.application.service.payment;

import com.atelie.ecommerce.api.payment.dto.PaymentMetadata;
import com.atelie.ecommerce.api.payment.dto.PaymentResponse;
import java.util.Map;
import com.atelie.ecommerce.application.service.payment.dto.CreatePixPaymentRequest;
import com.atelie.ecommerce.domain.payment.model.SavedCard;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.domain.payment.model.PaymentRequest;
import com.atelie.ecommerce.domain.payment.model.TransactionResult;
import com.atelie.ecommerce.domain.payment.model.TransactionSearchResult;
import com.atelie.ecommerce.domain.payment.port.PaymentGatewayPort;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.exception.ForbiddenException;
import com.atelie.ecommerce.domain.exception.PaymentProcessingException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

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
        if (order.getTotalAmount().compareTo(amount) != 0) {
            throw new ForbiddenException("Divergência de valores no pagamento.");
        }

        // Se tiver cardId e customerId, mas não token, tenta gerar token (One-Click)
        String customerId = request.getCustomerId();
        String cardId = request.getCardId();
        String token = request.getToken();

        if (cardId != null && customerId != null && token == null) {
            token = gatewayPort.createCardToken(customerId, cardId, null);
            request = request.toBuilder().token(token).build();
        }

        TransactionResult result = gatewayPort.processPayment(request);

        if (result.isError()) {
            throw new PaymentProcessingException("Falha no pagamento: " + result.getErrorMessage());
        }

        Map<String, Object> raw = result.getRawPayload();
        
        PaymentMetadata.CardMetadata cardMetadata = null;
        if (raw != null && raw.get("card") instanceof Map<?, ?> cardRaw) {
            cardMetadata = new PaymentMetadata.CardMetadata(
                (String) cardRaw.get("id"),
                (String) cardRaw.get("last_four_digits"),
                cardRaw.get("expiration_month") instanceof Integer m ? m : null,
                cardRaw.get("expiration_year") instanceof Integer y ? y : null,
                (String) cardRaw.get("cardholder_name")
            );
        }

        PaymentMetadata metadata = null;
        if (raw != null) {
            metadata = new PaymentMetadata(
                (String) raw.get("qr_code"),
                (String) raw.get("qr_code_base64"),
                (String) raw.get("status_detail"),
                (String) raw.get("external_id"),
                (String) raw.get("mp_public_key_used"),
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
    public TransactionResult getInstallments(BigDecimal amount, String bin, String paymentMethodId) {
        return gatewayPort.getInstallments(amount, bin, paymentMethodId);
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
