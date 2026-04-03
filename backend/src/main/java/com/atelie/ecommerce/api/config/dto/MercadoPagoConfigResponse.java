package com.atelie.ecommerce.api.config.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Data Transfer Object for public Mercado Pago configuration.
 * Contains only public-facing keys and method states.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record MercadoPagoConfigResponse(
    String publicKey,
    Boolean pixActive,
    Double pixDiscountPercent,
    Boolean cardActive,
    Integer maxInstallments,
    Integer interestFree,
    Boolean boletoActive,
    Boolean enabled,
    String reason,
    String message
) {
    public static MercadoPagoConfigResponse of(String publicKey, boolean pixActive, double pixDiscountPercent, 
                                              boolean cardActive, int maxInstallments, int interestFree, boolean boletoActive) {
        return new MercadoPagoConfigResponse(publicKey, pixActive, pixDiscountPercent, cardActive, 
                                           maxInstallments, interestFree, boletoActive, true, null, null);
    }

    public static MercadoPagoConfigResponse disabled(String reason, String message) {
        return new MercadoPagoConfigResponse(null, null, null, null, null, null, null, false, reason, message);
    }
}
