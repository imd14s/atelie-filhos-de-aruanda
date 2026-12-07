package com.atelie.ecommerce.domain.finance.model;

/**
 * Forma de pagamento de uma venda manual. Define se a taxa do meio de pagamento
 * da empresa entra nos custos variáveis da venda.
 */
public enum SalePaymentMethod {

	/** Dinheiro: sem taxa de pagamento. */
	CASH(false),
	/** PIX: com taxa de pagamento. */
	PIX(true),
	/** Cartão de crédito ou débito: com taxa de pagamento. */
	CARD(true),
	/** Outra forma (transferência, fiado): sem taxa de pagamento. */
	OTHER(false);

	private final boolean chargesPaymentFee;

	/**
	 * Cria a forma de pagamento.
	 *
	 * @param chargesPaymentFee indica se a taxa de pagamento da empresa incide
	 */
	SalePaymentMethod(boolean chargesPaymentFee) {
		this.chargesPaymentFee = chargesPaymentFee;
	}

	/**
	 * Indica se a taxa de pagamento da empresa incide nesta forma.
	 *
	 * @return true para PIX e cartão
	 */
	public boolean chargesPaymentFee() {
		return chargesPaymentFee;
	}
}
