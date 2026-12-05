package com.atelie.ecommerce.domain.finance.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Ponto diário de vendas pagas do site.
 *
 * <p>
 * O site não possui data de pagamento própria; por isso o corte usa a data de
 * criação do pedido, já convertida para o fuso America/Sao_Paulo.
 * </p>
 *
 * @param date   dia do pedido
 * @param amount valor total pago no dia
 */
public record SiteSale(LocalDate date, BigDecimal amount) {
}
