package com.atelie.ecommerce.application.dto.shipping;

import lombok.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Resposta de cotação de frete consolidada.
 * Refatorada para tipagem forte e conformidade CamelCase no Ateliê na Fase 12-B.
 */
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ShippingQuoteResponse {

    private String provider;
    private boolean eligible;
    private boolean freeShippingApplied;
    private BigDecimal shippingCost;
    private BigDecimal freeShippingThreshold;
    
    @Builder.Default
    private List<ShippingOptionResponse> options = new ArrayList<>();
}
