package com.atelie.ecommerce.infrastructure.payment;

import com.atelie.ecommerce.application.service.payment.MercadoPagoCustomerClient;
import com.atelie.ecommerce.domain.payment.port.PaymentGatewayPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Adaptador de infraestrutura para o Mercado Pago que implementa a interface de domínio.
 */
@Component
@RequiredArgsConstructor
public class MercadoPagoGatewayAdapter implements PaymentGatewayPort {

    private final MercadoPagoCustomerClient client;

    @Override
    public String getOrCreateCustomerId(UUID userId) {
        return client.getOrCreateCustomerId(userId);
    }

    @Override
    public void saveCard(String customerId, String cardToken) {
        client.saveCard(customerId, cardToken);
    }

    @Override
    public List<Map<String, Object>> listCards(String customerId) {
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
}
