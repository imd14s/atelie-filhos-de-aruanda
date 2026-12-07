package com.atelie.ecommerce.application.dto.marketing;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import com.atelie.ecommerce.domain.marketing.model.EmailCampaign;
import com.fasterxml.jackson.annotation.JsonProperty;

public record EmailCampaignRequest(@NotBlank(message = "O nome da campanha é obrigatório") String name,
@NotBlank(message = "O assunto do e-mail é obrigatório") String subject,
@NotBlank(message = "O conteúdo do e-mail é obrigatório") String content, String audience,
@JsonProperty("signatureId") UUID signatureIdentifier,
LocalDateTime scheduledAt,
@Size(max = 150, message = "O texto de prévia deve ter no máximo 150 caracteres") String preheader) {
public String getTitle() {
    return name();
}

public EmailCampaign toDomain(UUID identifier) {
return EmailCampaign.builder().id(identifier).name(name).subject(subject).content(content).preheader(preheader).audience(audience)
.signatureId(signatureIdentifier).scheduledAt(scheduledAt).build();
}
}
