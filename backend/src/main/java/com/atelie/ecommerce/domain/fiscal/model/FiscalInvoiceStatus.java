package com.atelie.ecommerce.domain.fiscal.model;

/**
 * Situação de uma nota fiscal emitida pela loja.
 *
 * <ul>
 * <li>{@link #PROCESSING}: número reservado, aguardando resposta da Sefaz.</li>
 * <li>{@link #AUTHORIZED}: autorizada (cStat 100), tem valor fiscal.</li>
 * <li>{@link #REJECTED}: recusada pela Sefaz; pode ser corrigida e reenviada.</li>
 * <li>{@link #FAILED}: falha de comunicação; pode ser reenviada.</li>
 * <li>{@link #CANCELED}: cancelada por evento registrado na Sefaz.</li>
 * </ul>
 */
public enum FiscalInvoiceStatus {
	PROCESSING, AUTHORIZED, REJECTED, FAILED, CANCELED
}
