package com.atelie.ecommerce.application.dto.marketing;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;

public record EmailTemplateRequest(@NotBlank(message = "O nome do template é obrigatório") String name,
		@NotBlank(message = "O assunto do e-mail é obrigatório") String subject,
		@NotBlank(message = "O conteúdo do e-mail é obrigatório") String content, UUID signatureId,
		@NotNull(message = "O tipo de automação é obrigatório") AutomationType automationType,
		String automationDescription, boolean active) {
	public String getTitle() {
		return name();
	}
public EmailTemplate toDomain(UUID identifier) {
return EmailTemplate.builder().id(identifier).name(name).subject(subject).content(content).signatureId(signatureId)
.automationType(automationType).automationDescription(automationDescription).active(active).build();
}
}
