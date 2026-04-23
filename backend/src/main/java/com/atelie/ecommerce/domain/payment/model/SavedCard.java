package com.atelie.ecommerce.domain.payment.model;

import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.With;

/**
 * Modelo de domínio puro para representar um cartão salvo no gateway.
 * Independente de provedores externos (Mercado Pago, Stripe, etc).
 */
@Data
@With
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SavedCard implements Serializable {
 	private String cardId;

 	public String getId() {
 		return cardId;
 	}
 	private String lastFourDigits;
 	private String issuerName;
 	private String paymentMethodId;
 	private String thumbnail;
 	private Integer expirationMonth;
 	private Integer expirationYear;

 	// Indica se houve erro no processamento do cartão no gateway
 	private boolean error;
 	private String message;

 	public static SavedCardBuilder builder() {
 		return new SavedCardBuilder();
 	}

 	public static class SavedCardBuilder {
 		public SavedCardBuilder id(String id) {
 			this.cardId = id;
 			return this;
 		}
 	}
 }
