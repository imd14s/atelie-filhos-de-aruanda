package com.atelie.ecommerce.domain.fiscal.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

/**
 * Rascunho completo de uma NF-e, montado a partir de um pedido ou venda manual
 * e completado pelo admin antes da emissão.
 *
 * @param sourceType      origem da venda (pedido ou venda manual)
 * @param sourceId        identificador do pedido ou da venda manual
 * @param sourceLabel     identificação amigável (número do pedido ou produto)
 * @param recipient       destinatário (cliente)
 * @param items           itens vendidos
 * @param shippingAmount  valor do frete cobrado do cliente
 * @param discountAmount  desconto total concedido
 * @param paymentMethod   meio de pagamento
 * @param inPerson        {@code true} quando a venda foi presencial
 * @param additionalInfo  informações complementares impressas na nota
 */
public record InvoiceDraft(FiscalInvoiceSource sourceType, UUID sourceId, String sourceLabel,
		InvoiceRecipient recipient, List<InvoiceItem> items, BigDecimal shippingAmount, BigDecimal discountAmount,
		InvoicePaymentMethod paymentMethod, boolean inPerson, String additionalInfo) {

	/**
	 * Soma o valor bruto de todos os itens.
	 *
	 * @return total dos produtos com 2 casas decimais
	 */
	public BigDecimal productsTotal() {
		if (items == null) {
			return BigDecimal.ZERO.setScale(2);
		}
		return items.stream().map(InvoiceItem::grossValue).reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2,
				RoundingMode.HALF_UP);
	}

	/**
	 * Calcula o valor total da nota: produtos + frete - desconto.
	 *
	 * @return valor total com 2 casas decimais
	 */
	public BigDecimal invoiceTotal() {
		return productsTotal().add(safeAmount(shippingAmount)).subtract(safeAmount(discountAmount)).setScale(2,
				RoundingMode.HALF_UP);
	}

	/**
	 * Converte valores nulos em zero com 2 casas decimais.
	 *
	 * @param amount valor possivelmente nulo
	 * @return valor informado ou zero
	 */
	public static BigDecimal safeAmount(BigDecimal amount) {
		return amount == null ? BigDecimal.ZERO.setScale(2) : amount.setScale(2, RoundingMode.HALF_UP);
	}
}
