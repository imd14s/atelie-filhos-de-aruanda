package com.atelie.ecommerce.domain.payment.model;

import java.io.Serializable;

/**
 * Modelo de domínio puro para representar um cartão salvo no gateway.
 * Independente de provedores externos (Mercado Pago, Stripe, etc).
 */
public class SavedCard implements Serializable {
 	private String cardId;
 	private String lastFourDigits;
 	private String issuerName;
 	private String paymentMethodId;
 	private String thumbnail;
 	private Integer expirationMonth;
 	private Integer expirationYear;
 	private boolean error;
 	private String message;

    public SavedCard() {}

 	public String getId() { return cardId; }
 	public String getCardId() { return cardId; }
 	public void setCardId(String cardId) { this.cardId = cardId; }
 	public String getLastFourDigits() { return lastFourDigits; }
 	public void setLastFourDigits(String lastFourDigits) { this.lastFourDigits = lastFourDigits; }
 	public String getIssuerName() { return issuerName; }
 	public void setIssuerName(String issuerName) { this.issuerName = issuerName; }
 	public String getPaymentMethodId() { return paymentMethodId; }
 	public void setPaymentMethodId(String paymentMethodId) { this.paymentMethodId = paymentMethodId; }
 	public String getThumbnail() { return thumbnail; }
 	public void setThumbnail(String thumbnail) { this.thumbnail = thumbnail; }
 	public Integer getExpirationMonth() { return expirationMonth; }
 	public void setExpirationMonth(Integer expirationMonth) { this.expirationMonth = expirationMonth; }
 	public Integer getExpirationYear() { return expirationYear; }
 	public void setExpirationYear(Integer expirationYear) { this.expirationYear = expirationYear; }
 	public boolean isError() { return error; }
 	public void setError(boolean error) { this.error = error; }
 	public String getMessage() { return message; }
 	public void setMessage(String message) { this.message = message; }

 	public static SavedCardBuilder builder() {
 		return new SavedCardBuilder();
 	}

 	public static class SavedCardBuilder {
        private String cardId;
        private String lastFourDigits;
        private String issuerName;
        private String paymentMethodId;
        private String thumbnail;
        private Integer expirationMonth;
        private Integer expirationYear;
        private boolean error;
        private String message;

 		public SavedCardBuilder id(String id) {
 			this.cardId = id;
 			return this;
 		}
        public SavedCardBuilder cardId(String cardId) { this.cardId = cardId; return this; }
        public SavedCardBuilder lastFourDigits(String lastFourDigits) { this.lastFourDigits = lastFourDigits; return this; }
        public SavedCardBuilder issuerName(String issuerName) { this.issuerName = issuerName; return this; }
        public SavedCardBuilder paymentMethodId(String paymentMethodId) { this.paymentMethodId = paymentMethodId; return this; }
        public SavedCardBuilder thumbnail(String thumbnail) { this.thumbnail = thumbnail; return this; }
        public SavedCardBuilder expirationMonth(Integer expirationMonth) { this.expirationMonth = expirationMonth; return this; }
        public SavedCardBuilder expirationYear(Integer expirationYear) { this.expirationYear = expirationYear; return this; }
        public SavedCardBuilder error(boolean error) { this.error = error; return this; }
        public SavedCardBuilder message(String message) { this.message = message; return this; }

        public SavedCard build() {
            SavedCard card = new SavedCard();
            card.setCardId(cardId);
            card.setLastFourDigits(lastFourDigits);
            card.setIssuerName(issuerName);
            card.setPaymentMethodId(paymentMethodId);
            card.setThumbnail(thumbnail);
            card.setExpirationMonth(expirationMonth);
            card.setExpirationYear(expirationYear);
            card.setError(error);
            card.setMessage(message);
            return card;
        }
 	}
}
