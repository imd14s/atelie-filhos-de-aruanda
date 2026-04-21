package com.atelie.ecommerce.domain.payment.port;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.atelie.ecommerce.domain.payment.model.PaymentRequest;
import com.atelie.ecommerce.domain.payment.model.SavedCard;
import com.atelie.ecommerce.domain.payment.model.TransactionResult;
import com.atelie.ecommerce.domain.payment.model.TransactionSearchResult;

/**
 * Porta de domínio para abstrair as operações de gateways de pagamento.
 * Permite que o sistema seja independente de um provedor específico (Mercado Pago, Stripe, etc).
 */
public interface PaymentGatewayPort {

    /**
     * Obtém ou cria um ID de cliente no gateway para o usuário informado.
     */
    String getOrCreateCustomerId(UUID userId);

    /**
     * Salva um cartão no perfil do cliente do gateway.
     */
    SavedCard saveCard(String customerId, String cardToken);

    /**
     * Lista cartões salvos do cliente.
     */
    List<SavedCard> listCards(String customerId);

    /**
     * Cria um token de cartão a partir de um cardId salvo (One-Click Pay).
     */
    String createCardToken(String customerId, String cardId, String securityCode);
    
    /**
     * Deleta um cartão do perfil do cliente.
     */
    void deleteCard(String customerId, String cardId);

    /**
     * Processa um pagamento (PIX, Crédito, etc) baseado no modelo de domínio.
     */
    TransactionResult processPayment(PaymentRequest request);

    /**
     * Realiza o estorno (parcial ou total) de um pagamento.
     */
    TransactionResult refund(String externalId, BigDecimal amount);

    /**
     * Busca um pagamento pela referência externa (Merchant Order ID).
     */
    TransactionResult searchByReference(String externalReference);

    /**
     * Obtém as opções de parcelamento para um valor e bin de cartão.
     */
    TransactionResult getInstallments(BigDecimal amount, String bin, String paymentMethodId);

    /**
     * Busca transações de forma paginada para gestão administrativa.
     */
    TransactionSearchResult searchTransactions(int page, int size);

    /**
     * Busca um pagamento específico pelo seu ID no provedor externo.
     */
    TransactionResult findByExternalId(String externalId, boolean isLiveMode);

    // ========== Assinaturas Recorrentes ==========

    /**
     * Cria uma assinatura recorrente no gateway.
     * @return ID da assinatura no gateway
     */
    String createSubscription(Map<String, Object> subscriptionData);

    /**
     * Cancela uma assinatura no gateway.
     */
    void cancelSubscription(String subscriptionId);

    /**
     * Busca uma assinatura pelo ID.
     */
    Map<String, Object> getSubscription(String subscriptionId);

    /**
     * Processa uma cobrança de assinatura.
     */
    TransactionResult chargeSubscription(String subscriptionId, BigDecimal amount);
}
