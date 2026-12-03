package com.atelie.ecommerce.domain.finance.model;

import java.math.BigDecimal;

/**
 * Parâmetros globais do controle financeiro.
 *
 * @param siteMarginPercent margem estimada aplicada ao VGV do site, em fração
 *                          (0.5 = 50%). Quando nula, o lucro do site não é
 *                          estimado e o painel informa que a margem não foi
 *                          configurada.
 */
public record FinanceSettings(BigDecimal siteMarginPercent) {
}
