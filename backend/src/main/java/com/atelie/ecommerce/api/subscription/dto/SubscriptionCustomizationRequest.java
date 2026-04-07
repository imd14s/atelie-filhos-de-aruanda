package com.atelie.ecommerce.api.subscription.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionCustomizationRequest {

    @NotNull(message = "ID do template é obrigatório")
    private UUID templateId;

    @NotNull(message = "ID do plano é obrigatório")
    private UUID planId;

    private List<UUID> selectedProductIds;

    private String frequency;

    @Builder.Default
    private Integer quantity = 1;

    private String notes;
}
