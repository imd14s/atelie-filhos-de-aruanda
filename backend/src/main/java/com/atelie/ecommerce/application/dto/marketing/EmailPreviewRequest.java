package com.atelie.ecommerce.application.dto.marketing;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import com.atelie.ecommerce.domain.marketing.model.AutomationType;

/**
 * Request body for the faithful e-mail preview and for test sends.
 * Carries the template being edited (not necessarily saved) and the simulated-data scenario.
 *
 * @param automationType automation type (null = generic e-mail, e.g. campaign)
 * @param subject        subject with placeholders (optional)
 * @param content        body HTML with placeholders
 * @param signatureId    optional signature id
 * @param scenarioId     simulated-data scenario id (null = "default")
 * @param preheader      inbox preview text being edited (blank = extracted from the body)
 */
public record EmailPreviewRequest(
        AutomationType automationType,
        @Size(max = 500, message = "O assunto deve ter no máximo 500 caracteres") String subject,
        @NotBlank(message = "O conteúdo do e-mail é obrigatório")
        @Size(max = 500_000, message = "O conteúdo do e-mail é grande demais") String content,
        UUID signatureId,
        @Size(max = 50) String scenarioId,
        @Size(max = 150, message = "O texto de prévia deve ter no máximo 150 caracteres") String preheader
) {}
