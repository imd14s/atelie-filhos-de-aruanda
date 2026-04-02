package com.atelie.ecommerce.domain.payment.port;

import java.util.List;
import java.util.Map;
import java.util.UUID;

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
    void saveCard(String customerId, String cardToken);

    /**
     * Lista cartões salvos do cliente.
     */
    List<Map<String, Object>> listCards(String customerId);

    /**
     * Cria um token de cartão a partir de um cardId salvo (One-Click Pay).
     */
    String createCardToken(String customerId, String cardId, String securityCode);
    
    /**
     * Deleta um cartão do perfil do cliente.
     */
    void deleteCard(String customerId, String cardId);
}
