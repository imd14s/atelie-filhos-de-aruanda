package com.atelie.ecommerce.application.dto.marketing;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;



public record CampaignStatusUpdateRequest(
    @NotBlank(message = "O status é obrigatório")
    @Pattern(regexp = "^(?i)(START|CANCEL|PAUSE|RESUME)$", message = "Status inválido. Use START, CANCEL, PAUSE ou RESUME")
    String action
) {}
