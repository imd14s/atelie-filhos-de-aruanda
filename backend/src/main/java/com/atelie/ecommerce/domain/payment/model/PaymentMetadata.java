package com.atelie.ecommerce.domain.payment.model;

/**
 * Metadados detalhados para o resultado de pagamentos.
 */
public record PaymentMetadata(
    String qrCode,
    String qrCodeBase64,
    String statusDetail,
    String externalId,
    String mpPublicKeyUsed,
    CardMetadata card
) {
    public record CardMetadata(
        String id,
        String lastFourDigits,
        Integer expirationMonth,
        Integer expirationYear,
        String cardholderName
    ) {}
}
