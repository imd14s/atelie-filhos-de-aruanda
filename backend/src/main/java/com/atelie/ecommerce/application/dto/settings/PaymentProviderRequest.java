package com.atelie.ecommerce.application.dto.settings;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

 
 
/**
 * DTO para atualização de Provedor de Pagamento.
 * Segue o padrão de isolamento da camada API.
 */
public record PaymentProviderRequest(
    @NotBlank(message = "O nome do provedor é obrigatória")
    String name,
    
    @NotNull(message = "A configuração de parcelamento é obrigatória")
    InstallmentConfigRequest installments
) {}
