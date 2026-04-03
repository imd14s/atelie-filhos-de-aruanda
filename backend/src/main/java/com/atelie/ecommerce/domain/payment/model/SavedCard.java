package com.atelie.ecommerce.domain.payment.model;

import lombok.Builder;
import lombok.Getter;

import java.io.Serializable;

/**
 * Modelo de domínio puro para representar um cartão salvo no gateway.
 * Independente de provedores externos (Mercado Pago, Stripe, etc).
 */
@Getter
@Builder
public class SavedCard implements Serializable {
    private final String id;
    private final String lastFourDigits;
    private final String issuerName;
    private final String paymentMethodId;
    private final String thumbnail;
    private final Integer expirationMonth;
    private final Integer expirationYear;
    
    // Indica se houve erro no processamento do cartão no gateway
    private final boolean error;
    private final String message;
}
