package com.atelie.ecommerce.application.dto.fiscal;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Dados da nota a emitir: o rascunho pré-preenchido pelo sistema e completado
 * pelo admin.
 *
 * @param sourceType     ORDER ou MANUAL_SALE
 * @param sourceId       pedido ou venda manual
 * @param sourceLabel    descrição da venda
 * @param recipient      destinatário
 * @param items          itens
 * @param shippingAmount frete
 * @param discountAmount desconto
 * @param paymentMethod  forma de pagamento (CASH, CREDIT_CARD, DEBIT_CARD,
 *                       BANK_SLIP, PIX, OTHER)
 * @param inPerson       venda presencial
 * @param additionalInfo informações complementares
 */
public record InvoiceDraftPayload(
		@NotNull(message = "Informe a origem da venda") @Pattern(regexp = "ORDER|MANUAL_SALE", message = "Origem inválida") String sourceType,
		@NotNull(message = "Informe a venda") UUID sourceId,
		@Size(max = 120, message = "Descrição da venda muito longa") String sourceLabel,
		@Valid InvoiceRecipientPayload recipient,
		@Size(max = 990, message = "A nota aceita no máximo 990 itens") List<@Valid InvoiceItemPayload> items,
		BigDecimal shippingAmount, BigDecimal discountAmount,
		@Pattern(regexp = "CASH|CREDIT_CARD|DEBIT_CARD|BANK_SLIP|PIX|OTHER", message = "Forma de pagamento inválida") String paymentMethod,
		boolean inPerson,
		@Size(max = 2000, message = "Informações complementares com no máximo 2000 caracteres") String additionalInfo) {
}
