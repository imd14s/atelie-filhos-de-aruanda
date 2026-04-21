package com.atelie.ecommerce.domain.payment.model;

import java.math.BigDecimal;
import java.util.Map;
import lombok.Builder;
import lombok.Getter;

/**
 * Modelo de domínio para o resultado de uma transação de pagamento.
 * Encapsula o status e detalhes específicos do provedor de forma padronizada.
 */
@Getter
@Builder
public class TransactionResult {
    private final String externalId;
    private final String externalReference;
    private final String status;
    private final String statusDetail;
    private final String paymentMethodId;
    private final BigDecimal amount;
    private final String qrCode;
    private final String qrCodeBase64;
    private final String ticketUrl;
    private final boolean error;
    private final String errorMessage;
    private final boolean sandbox;
    private final Map<String, Object> rawPayload;
}
