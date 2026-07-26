package com.atelie.ecommerce.application.dto.payment;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Metadados detalhados para o resultado de pagamentos. Substitui o Map<String,
 * Object> genérico do PaymentResponse.
 */
public record PaymentMetadata(@JsonProperty("qr_code") String qrCode,
		@JsonProperty("qr_code_base64") String qrCodeBase64, @JsonProperty("status_detail") String statusDetail,
		@JsonProperty("external_id") String externalId, @JsonProperty("mp_public_key_used") String mpPublicKeyUsed,
		@JsonProperty("date_of_expiration") String dateOfExpiration,
		@JsonProperty("card") CardMetadata card) {
	public record CardMetadata(@JsonProperty("id") String id, @JsonProperty("last_four_digits") String lastFourDigits,
			@JsonProperty("expiration_month") Integer expirationMonth,
			@JsonProperty("expiration_year") Integer expirationYear,
			@JsonProperty("cardholder_name") String cardholderName) {
	}
}
