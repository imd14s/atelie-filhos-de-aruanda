package com.atelie.ecommerce.application.dto.marketing;

import java.time.LocalDateTime;
import java.util.UUID;

import com.atelie.ecommerce.domain.marketing.model.EmailCampaign;
import jakarta.validation.constraints.NotBlank;



public record EmailCampaignRequest(
    @NotBlank(message = "O nome da campanha é obrigatório")
    String name,
    
    @NotBlank(message = "O assunto do e-mail é obrigatório")
    String subject,
    
    @NotBlank(message = "O conteúdo do e-mail é obrigatório")
    String content,
    
    String audience,
    UUID signatureId,
    LocalDateTime scheduledAt
) {
    public EmailCampaign toDomain(UUID id) {
        return EmailCampaign.builder()
            .id(id)
            .name(name)
            .subject(subject)
            .content(content)
            .audience(audience)
            .signatureId(signatureId)
            .scheduledAt(scheduledAt)
            .build();
    }
}
