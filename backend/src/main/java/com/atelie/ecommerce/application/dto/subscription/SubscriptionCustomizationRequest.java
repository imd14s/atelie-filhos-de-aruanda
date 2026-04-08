package com.atelie.ecommerce.application.dto.subscription;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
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

    @NotEmpty(message = "Seleção de produtos é obrigatória")
    private List<UUID> selectedProductIds;

    @NotBlank(message = "Frequência é obrigatória")
    private String frequency;

    @Builder.Default
    private Integer quantity = 1;

    private String notes;
}
