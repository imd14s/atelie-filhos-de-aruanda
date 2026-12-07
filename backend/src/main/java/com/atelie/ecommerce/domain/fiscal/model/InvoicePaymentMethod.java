package com.atelie.ecommerce.domain.fiscal.model;

/**
 * Meio de pagamento informado no grupo de pagamento da NF-e (tPag do MOC 7.0).
 */
public enum InvoicePaymentMethod {
	CASH("01"), CREDIT_CARD("03"), DEBIT_CARD("04"), BANK_SLIP("15"), PIX("17"), OTHER("99");

	private final String sefazCode;

	/**
	 * Cria o meio de pagamento com o código oficial da Sefaz.
	 *
	 * @param sefazCode código tPag
	 */
	InvoicePaymentMethod(String sefazCode) {
		this.sefazCode = sefazCode;
	}

	/**
	 * Devolve o código tPag oficial.
	 *
	 * @return código de dois dígitos
	 */
	public String getSefazCode() {
		return sefazCode;
	}

	/**
	 * Converte o texto livre de forma de pagamento do pedido em meio de pagamento
	 * da NF-e.
	 *
	 * @param paymentText forma de pagamento do pedido (ex.: "pix", "credit_card")
	 * @return meio de pagamento correspondente, ou {@link #OTHER} quando
	 *         desconhecido
	 */
	public static InvoicePaymentMethod fromOrderPayment(String paymentText) {
		if (paymentText == null) {
			return OTHER;
		}
		String normalized = paymentText.trim().toLowerCase(java.util.Locale.ROOT);
		if (normalized.contains("pix")) {
			return PIX;
		}
		if (normalized.contains("debit") || normalized.contains("débito") || normalized.contains("debito")) {
			return DEBIT_CARD;
		}
		if (normalized.contains("credit") || normalized.contains("card") || normalized.contains("cart")) {
			return CREDIT_CARD;
		}
		if (normalized.contains("boleto") || normalized.contains("ticket") || normalized.contains("bolbradesco")) {
			return BANK_SLIP;
		}
		if (normalized.contains("cash") || normalized.contains("dinheiro")) {
			return CASH;
		}
		return OTHER;
	}
}
