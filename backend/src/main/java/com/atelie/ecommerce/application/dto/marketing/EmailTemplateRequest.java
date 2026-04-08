package com.atelie.ecommerce.application.dto.marketing;

import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record EmailTemplateRequest(
    @NotBlank(message = "O nome do template é obrigatório")
    String name,
    
    @NotBlank(message = "O assunto do e-mail é obrigatório")
    String subject,
    
    @NotBlank(message = "O conteúdo do e-mail é obrigatório")
    String content,
    
    UUID signatureId,
    
    @NotNull(message = "O tipo de automação é obrigatório")
    AutomationType automationType,
    
    String automationDescription,
    
    boolean isActive
) {
    public EmailTemplate toDomain(UUID id) {
        return EmailTemplate.builder()
            .id(id)
            .name(name)
            .subject(subject)
            .content(content)
            .signatureId(signatureId)
            .automationType(automationType)
            .automationDescription(automationDescription)
            .isActive(isActive)
            .build();
    }
}
