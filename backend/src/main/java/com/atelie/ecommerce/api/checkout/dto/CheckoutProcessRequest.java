package com.atelie.ecommerce.api.checkout.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public record CheckoutProcessRequest(
    @NotBlank(message = "Nome do cliente é obrigatório") String customerName,
    @NotBlank(message = "Email do cliente é obrigatório") @Email(message = "Email inválido") String customerEmail,
    String paymentMethod,
    String paymentMethodId,
    String paymentToken,
    String cardId,
    String customerDocument,
    String customerDocumentType,
    @Min(value = 1, message = "Mínimo 1 parcela") @Max(value = 12, message = "Máximo 12 parcelas") Integer installments,
    @NotNull(message = "O pedido deve conter itens") @Size(min = 1, message = "O pedido deve conter ao menos 1 item") List<@Valid CheckoutItemRequest> items,
    @Valid CheckoutShippingRequest shipping,
    String couponCode,
    BigDecimal discount,
    Boolean saveCard,
    String issuerId,
    String utm_source,
    String utm_medium,
    String utm_campaign,
    String deviceId,
    String customerPhone,
    String securityCode
) {
    public CheckoutProcessRequest {
        if (paymentMethod == null || paymentMethod.isBlank()) {
            paymentMethod = "pix";
        }
        if (installments == null) {
            installments = 1;
        }
        if (discount == null) {
            discount = BigDecimal.ZERO;
        }
        if (saveCard == null) {
            saveCard = false;
        }
    }
}
