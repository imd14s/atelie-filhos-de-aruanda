package com.atelie.ecommerce.application.dto.marketing;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;

public record EmailTemplateRequest(
        @NotBlank(message = "O nome do template é obrigatório", groups = Create.class) String name,
        @NotBlank(message = "O assunto do e-mail é obrigatório", groups = Create.class) String subject,
        @NotBlank(message = "O conteúdo do e-mail é obrigatório", groups = Create.class) String content,
        UUID signatureId,
        @NotNull(message = "O tipo de automação é obrigatório", groups = Create.class) AutomationType automationType,
        String automationDescription,
        boolean active,
        @Size(max = 150, message = "O texto de prévia deve ter no máximo 150 caracteres",
                groups = {Create.class, Update.class}) String preheader) {

    public interface Create {}
    public interface Update {}

    public String getTitle() {
        return name();
    }

    public EmailTemplate toDomain(UUID identifier) {
        return EmailTemplate.builder()
                .id(identifier)
                .name(name)
                .subject(subject)
                .content(content)
                .preheader(preheader)
                .signatureId(signatureId)
                .automationType(automationType)
                .automationDescription(automationDescription)
                .active(active)
                .build();
    }
}
