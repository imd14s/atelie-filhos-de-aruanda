package com.atelie.ecommerce.application.dto.marketing;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;

/**
 * Request body for previewing a draft template (not yet saved).
 * Receives the raw HTML content + automation type + optional signatureId,
 * returns rendered HTML with mock context values substituted.
 */
public record PreviewDraftRequest(
        @NotBlank(message = "O tipo de automação é obrigatório") String automationType,
        @NotBlank(message = "O conteúdo do e-mail é obrigatório") String content,
        UUID signatureId
) {}
