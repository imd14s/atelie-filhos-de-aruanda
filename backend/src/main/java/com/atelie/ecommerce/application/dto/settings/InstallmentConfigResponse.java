package com.atelie.ecommerce.application.dto.settings;

import java.math.BigDecimal;



/**
 * Configuração de parcelamento para o provedor de pagamento.
 * Substitui o Map genérico 'installments'.
 * Alinhado com a Fase 3 da Auditoria: Tipagem Estrita e Expurgo de Maps.
 */
public record InstallmentConfigResponse(
    boolean enabled,
    Integer maxInstallments,
    Integer freeInstallments,
    BigDecimal minInstallmentAmount,
    BigDecimal interestRate
) {}
