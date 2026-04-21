package com.atelie.ecommerce.domain.payment.model;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import lombok.Builder;
import lombok.Getter;

/**
 * Modelo de domínio para requisição de pagamento.
 * Garante tipagem forte e soberania do domínio sobre detalhes do gateway.
 */
@Getter
@Builder(toBuilder = true)
public class PaymentRequest {
    private final UUID orderId;
    private final String customerName;
    private final String customerEmail;
    private final String customerDocument;
    private final String customerPhone;
    private final BigDecimal amount;
    private final String paymentMethod;
    private final String paymentMethodId;
    private final String token;
    private final String cardId;
    private final Integer installments;
    private final String issuerId;
    private final String deviceId;
    private final String customerId; // Payer ID no gateway
    private final String addressStreet;
    private final String addressNumber;
    private final String addressComplement;
    private final String addressDistrict;
    private final String addressCity;
    private final String addressZipCode;
    private final String addressState;
    private final String addressCountry;
    private final List<PaymentItem> items;
    private final String securityCode;

    @Getter
    @Builder
    public static class PaymentItem {
        private final String id;
        private final String title;
        private final String description;
        private final String categoryId;
        private final Integer quantity;
        private final BigDecimal unitPrice;
    }
}
