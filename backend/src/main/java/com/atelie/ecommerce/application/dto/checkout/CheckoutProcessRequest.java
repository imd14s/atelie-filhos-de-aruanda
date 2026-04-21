package com.atelie.ecommerce.application.dto.checkout;

import java.math.BigDecimal;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.atelie.ecommerce.application.validator.ValidDocumentDynamically;
import com.atelie.ecommerce.application.validator.ValidPhoneBR;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;



@ValidDocumentDynamically(message = "{checkout.document.invalid}")
public record CheckoutProcessRequest(
    @NotBlank(message = "{checkout.name.required}")
    @Size(min = 2, max = 100, message = "{checkout.name.size}")
    String customerName,

    @NotBlank(message = "{checkout.email.required}")
    @Email(message = "{checkout.email.invalid}")
    String customerEmail,

    @NotBlank(message = "{checkout.payment.required}")
    String paymentMethod,

    String paymentMethodId,
    String paymentToken,
    String cardId,

    @NotBlank(message = "{checkout.document.required}")
    String customerDocument,

    @NotBlank(message = "{checkout.documentType.required}")
    String customerDocumentType,

    @Min(value = 1, message = "{checkout.installments.min}")
    @Max(value = 12, message = "{checkout.installments.max}")
    Integer installments,

    @NotNull(message = "{checkout.items.required}")
    @Size(min = 1, message = "{checkout.items.min}")
    List<@Valid CheckoutItemRequest> items,

    @Valid
    @NotNull(message = "{checkout.shipping.required}")
    CheckoutShippingRequest shipping,

    String couponCode,
    BigDecimal discount,
    Boolean saveCard,
    String issuerId,
    @JsonProperty("utm_source")
    String utm_source,
    @JsonProperty("utm_medium")
    String utm_medium,
    @JsonProperty("utm_campaign")
    String utm_campaign,
    String deviceId,

    @NotBlank(message = "{checkout.phone.required}")
    @ValidPhoneBR(message = "{checkout.phone.invalid}")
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
