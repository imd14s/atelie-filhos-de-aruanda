package com.atelie.ecommerce.application.dto.admin;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

 
 
/**
 * DTO para atualização de configuração de notificação interna.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StaffNotificationConfigRequest {
    
    @NotBlank(message = "O tipo de evento é obrigatório")
    private String eventType;
    
    private boolean enabled;
}
